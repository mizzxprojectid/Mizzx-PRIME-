package com.example.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.ScriptCategory
import com.example.data.ShellScriptEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

@Keep
@IgnoreExtraProperties
data class CloudScript(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val fileName: String = "",
    val description: String = "",
    val category: String = ScriptCategory.CUSTOM.name,
    val content: String = "",
    val autoRunOnConnect: Boolean = false,
    val runOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toScriptCategory(): ScriptCategory =
        ScriptCategory.entries.firstOrNull { it.name == category } ?: ScriptCategory.CUSTOM
}

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observeGlobalUserCount(): Flow<Long> = flow {
        val uid = requireUserId()
        val path = "stats/global"
        emitAll(
            db.collection("stats").document("global")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) snapshot.getLong("total") ?: 0L else 0L
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudScripts(userId: String): Flow<List<CloudScript>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi akun berubah; menolak akses lintas pengguna." }
        val path = "users/$userId/scripts"
        emitAll(
            db.collection("users").document(userId).collection("scripts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudScript::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserRegistered(
        userId: String,
        displayName: String?,
        appVersion: String,
        sdk: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah." }

            val safeVersion = appVersion.trim().ifEmpty { "1.0" }.take(40)
            val safeSdk = sdk.coerceIn(21, 100)
            val safeDisplayName = displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(100)

            val userRef = db.collection("users").document(userId)
            val existingSnap = userRef.get().await()

            if (existingSnap.exists()) {
                val updatePayload = buildMap<String, Any> {
                    if (safeDisplayName != null) put("displayName", safeDisplayName)
                    put("appVersion", safeVersion)
                    put("sdk", safeSdk)
                    put("lastSeen", FieldValue.serverTimestamp())
                }
                userRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    if (safeDisplayName != null) put("displayName", safeDisplayName)
                    put("appVersion", safeVersion)
                    put("sdk", safeSdk)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("lastSeen", FieldValue.serverTimestamp())
                }
                db.runBatch { batch ->
                    batch.set(userRef, createPayload)
                    batch.set(
                        db.collection("stats").document("global"),
                        mapOf("total" to FieldValue.increment(1)),
                        SetOptions.merge()
                    )
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun backupScripts(userId: String, scripts: List<ShellScriptEntity>): Result<Int> {
        val basePath = "users/$userId/scripts"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah." }
            if (scripts.isEmpty()) return Result.success(0)

            val colRef = db.collection("users").document(userId).collection("scripts")
            val existingIds = colRef.get().await().documents.map { it.id }.toSet()

            var uploaded = 0
            for (script in scripts) {
                val safeContent = script.content.take(MAX_CONTENT_LENGTH)
                if (safeContent.isEmpty()) continue

                val safeName = script.name.trim().ifEmpty { script.fileName.trim() }.ifEmpty { "Skrip" }.take(120)
                val safeFileName = script.fileName.trim().ifEmpty { "script.sh" }.take(120)
                val safeDescription = script.description.trim().take(500)
                val safeCategory = script.category.name
                val safeRunOrder = script.runOrder.coerceIn(0, 10000)

                val docId = toSafeCloudDocId(safeFileName)
                val docRef = colRef.document(docId)

                if (docId in existingIds) {
                    val updatePayload = mapOf<String, Any>(
                        "name" to safeName,
                        "fileName" to safeFileName,
                        "description" to safeDescription,
                        "category" to safeCategory,
                        "content" to safeContent,
                        "autoRunOnConnect" to script.autoRunOnConnect,
                        "runOrder" to safeRunOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mapOf<String, Any>(
                        "userId" to uid,
                        "name" to safeName,
                        "fileName" to safeFileName,
                        "description" to safeDescription,
                        "category" to safeCategory,
                        "content" to safeContent,
                        "autoRunOnConnect" to script.autoRunOnConnect,
                        "runOrder" to safeRunOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
                uploaded++
            }
            Result.success(uploaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudScript(userId: String, scriptId: String): Result<Unit> {
        val docPath = "users/$userId/scripts/$scriptId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah." }
            require(scriptId.isNotBlank() && SAFE_ID_REGEX.matches(scriptId)) {
                "ID skrip tidak valid."
            }
            db.collection("users").document(userId)
                .collection("scripts").document(scriptId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        private const val MAX_CONTENT_LENGTH = 200_000
        private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun toSafeCloudDocId(fileName: String): String {
            val slug = fileName.lowercase()
                .replace(Regex("[^a-z0-9_\\-]"), "_")
                .trim('_')
                .ifEmpty { "script" }
                .take(48)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(fileName.toByteArray(Charsets.UTF_8))
                .take(6)
                .joinToString("") { "%02x".format(it) }
            return "scr_${slug}_$digest"
        }
    }
}
