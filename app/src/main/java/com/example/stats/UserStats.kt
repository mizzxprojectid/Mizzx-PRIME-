package com.example.stats

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Penghitung pengguna anonim berbasis Firebase.
 *
 * Data yang dikirim (tanpa nama/email/IMEI/ID iklan):
 *   - UID anonim Firebase (acak, dibuat per-instalasi)
 *   - waktu pertama & terakhir dibuka, versi aplikasi, versi Android (SDK)
 *
 * Total pengguna disimpan di dokumen `stats/global.total` dan hanya naik 1 saat
 * sebuah instalasi baru terdaftar (diverifikasi oleh firestore.rules).
 * Jika Firebase belum dikonfigurasi, semua fungsi diam-diam tidak melakukan apa-apa.
 */
object UserStats {
    private const val PREFS = "prime_user_stats"
    private const val KEY_REGISTERED_UID = "registered_uid"
    private const val KEY_LAST_PING = "last_ping_ms"
    private const val PING_INTERVAL_MS = 24L * 60 * 60 * 1000

    private fun isConfigured(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private fun firestore(app: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))

    /** Daftarkan instalasi ini (sekali) dan perbarui "terakhir dibuka" maksimal 1x per hari. */
    suspend fun registerIfNeeded(context: Context) {
        val app = context.applicationContext
        if (!isConfigured(app)) return
        try {
            val auth = FirebaseAuth.getInstance()
            val uid = auth.currentUser?.uid ?: auth.signInAnonymously().await().user?.uid ?: return
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val db = firestore(app)
            val userRef = db.collection("users").document(uid)
            val version = runCatching {
                app.packageManager.getPackageInfo(app.packageName, 0).versionName
            }.getOrNull()?.takeIf { it.isNotBlank() }?.take(40) ?: "1.0"
            val sdk = Build.VERSION.SDK_INT.coerceIn(21, 100)

            if (prefs.getString(KEY_REGISTERED_UID, null) != uid) {
                val registered = runCatching {
                    db.runBatch { b ->
                        b.set(
                            userRef,
                            mapOf(
                                "userId" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "lastSeen" to FieldValue.serverTimestamp(),
                                "appVersion" to version,
                                "sdk" to sdk
                            )
                        )
                        b.set(
                            db.collection("stats").document("global"),
                            mapOf("total" to FieldValue.increment(1)),
                            SetOptions.merge()
                        )
                    }.await()
                }.isSuccess
                if (registered || touch(userRef, version, sdk)) {
                    prefs.edit().putString(KEY_REGISTERED_UID, uid).putLong(KEY_LAST_PING, now).apply()
                }
            } else if (now - prefs.getLong(KEY_LAST_PING, 0L) > PING_INTERVAL_MS) {
                if (touch(userRef, version, sdk)) {
                    prefs.edit().putLong(KEY_LAST_PING, now).apply()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Abaikan error jaringan/konfigurasi agar aplikasi tetap berjalan normal.
        }
    }

    private suspend fun touch(
        userRef: com.google.firebase.firestore.DocumentReference,
        version: String,
        sdk: Int
    ): Boolean = runCatching {
        userRef.update(
            mapOf(
                "lastSeen" to FieldValue.serverTimestamp(),
                "appVersion" to version,
                "sdk" to sdk
            )
        ).await()
    }.isSuccess

    /** Total pengguna terdaftar, atau null bila belum bisa diambil (offline / belum dikonfigurasi). */
    suspend fun fetchTotal(context: Context): Long? {
        val app = context.applicationContext
        if (!isConfigured(app)) return null
        return runCatching {
            firestore(app)
                .collection("stats").document("global")
                .get().await()
                .let { if (it.exists()) it.getLong("total") else 0L }
        }.getOrNull()
    }
}
