package com.example.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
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

/**
 * Info profil pengguna yang tersimpan di `/users/{userId}` untuk pencatatan statistik komunitas.
 */
@Keep
@IgnoreExtraProperties
data class UserInfoProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val appVersion: String = "",
    val sdk: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastSeen: Timestamp? = null
)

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

    /**
     * Mengamati total pengguna komunitas dari dokumen singleton non-PII `stats/global`.
     * Dapat dibaca langsung tanpa login Google sesuai aturan Firestore (`allow get: if true`).
     */
    fun observeGlobalUserCount(): Flow<Long> = flow {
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
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserInfoProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi akun berubah; menolak akses lintas pengguna." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserInfoProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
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
}
