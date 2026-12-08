package com.example.stats

import android.content.Context
import android.os.Build
import com.example.R
import com.example.cloud.CloudSyncRepository
import com.example.cloud.OperationType
import com.example.cloud.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Penghitung pengguna terdaftar berbasis Firebase Auth (Google Sign-In) & Cloud Firestore.
 * Tidak pernah memakai Anonymous Auth maupun instance database (default).
 */
object UserStats {
    private const val PREFS = "prime_user_stats"
    private const val KEY_REGISTERED_UID = "registered_uid"
    private const val KEY_LAST_PING = "last_ping_ms"
    private const val PING_INTERVAL_MS = 24L * 60 * 60 * 1000

    private fun isConfigured(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    /** Daftarkan pengguna Google yang sudah masuk dan perbarui lastSeen maksimal 1x/hari. */
    suspend fun registerIfNeeded(context: Context): Result<Unit> {
        val app = context.applicationContext
        if (!isConfigured(app)) return Result.success(Unit)
        val user = Firebase.auth.currentUser ?: return Result.success(Unit)
        val uid = user.uid
        if (uid.isBlank()) return Result.success(Unit)

        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val alreadyRegistered = prefs.getString(KEY_REGISTERED_UID, null) == uid
        val recentlyPinged = now - prefs.getLong(KEY_LAST_PING, 0L) <= PING_INTERVAL_MS
        if (alreadyRegistered && recentlyPinged) return Result.success(Unit)

        val version = runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0"

        val repo = CloudSyncRepository(app)
        val result = repo.ensureUserRegistered(
            userId = uid,
            displayName = user.displayName,
            appVersion = version,
            sdk = Build.VERSION.SDK_INT
        )
        if (result.isSuccess) {
            prefs.edit()
                .putString(KEY_REGISTERED_UID, uid)
                .putLong(KEY_LAST_PING, now)
                .apply()
        }
        return result
    }

    /** Total pengguna terdaftar dari database bernama, atau null bila belum login/offline. */
    suspend fun fetchTotal(context: Context): Long? {
        val app = context.applicationContext
        if (!isConfigured(app)) return null
        if (Firebase.auth.currentUser?.uid.isNullOrBlank()) return null

        val path = "stats/global"
        return try {
            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
            val snap = db.collection("stats").document("global").get().await()
            if (snap.exists()) snap.getLong("total") ?: 0L else 0L
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }
}
