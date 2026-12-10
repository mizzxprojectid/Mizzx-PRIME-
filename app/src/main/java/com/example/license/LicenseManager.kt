package com.example.license

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

/**
 * Penyimpanan + pemeriksaan lisensi di perangkat.
 * Key SELALU diverifikasi ulang tanda tangannya setiap check(), jadi mengubah
 * isi SharedPreferences tidak bisa memalsukan lisensi.
 *
 * [state] selalu berisi hasil pemeriksaan terakhir; UI cukup mengamatinya, sehingga
 * aktivasi/penonaktifan dari layar mana pun langsung tercermin di LicenseGate.
 */
class LicenseManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("mizzx_license", Context.MODE_PRIVATE)

    /** 8 byte identitas perangkat untuk pengikatan key. */
    val deviceId: ByteArray by lazy { computeDeviceId() }

    /** Tampilan untuk pengguna: A1B2-C3D4-E5F6-0718 */
    val deviceIdDisplay: String
        get() = deviceId.joinToString("") { "%02X".format(it) }.chunked(4).joinToString("-")

    private val _state = MutableStateFlow<LicenseResult>(LicenseResult.Invalid(LicenseError.MISSING))
    val state: StateFlow<LicenseResult> = _state.asStateFlow()

    init {
        check()
    }

    /** Key tersimpan dalam bentuk ternormalisasi (tanpa tanda hubung). */
    fun storedKey(): String? = prefs.getString(KEY_LICENSE, null)

    /** Key tersimpan dalam bentuk tampilan MZX1-AAAAAA-..., atau null. */
    fun storedKeyDisplay(): String? = storedKey()?.let { LicenseVerifier.formatKey(it) }

    fun check(nowMs: Long = System.currentTimeMillis()): LicenseResult {
        val key = storedKey()
        if (key == null) {
            val missing = LicenseResult.Invalid(LicenseError.MISSING)
            _state.value = missing
            return missing
        }
        val lastSeen = prefs.getLong(KEY_LAST_SEEN, 0L)
        val effective = if (nowMs + LicenseConfig.CLOCK_ROLLBACK_TOLERANCE_MS < lastSeen) lastSeen else nowMs

        val result = if (LicenseVerifier.isShortKey(key)) {
            verifyCachedOnlineKey(key, effective)
        } else {
            LicenseVerifier.verify(key, LicenseConfig.PUBLIC_KEY_HEX, deviceId, effective)
        }
        if (result.isValid && effective > lastSeen) {
            prefs.edit().putLong(KEY_LAST_SEEN, effective).apply()
        }
        _state.value = result
        return result
    }

    private fun verifyCachedOnlineKey(code: String, nowMs: Long): LicenseResult {
        val active = prefs.getBoolean(KEY_ONLINE_ACTIVE, false)
        if (!active) return LicenseResult.Invalid(LicenseError.KEY_REVOKED)
        val tierCode = prefs.getInt(KEY_ONLINE_TIER, -1)
        val tier = LicenseTier.fromCode(tierCode) ?: return LicenseResult.Invalid(LicenseError.MALFORMED)
        val expiryDay = prefs.getLong(KEY_ONLINE_EXPIRY_DAY, -1L)
        if (expiryDay < 0L) return LicenseResult.Invalid(LicenseError.MALFORMED)
        val today = nowMs / 86_400_000L
        if (expiryDay != 0L && today > expiryDay) {
            return LicenseResult.Invalid(LicenseError.EXPIRED)
        }
        val deviceBound = prefs.getBoolean(KEY_ONLINE_DEVICE_BOUND, true)
        return LicenseResult.Valid(
            LicenseInfo(
                tier = tier,
                expiryDay = expiryDay,
                deviceBound = deviceBound,
                serial = code
            )
        )
    }

    private fun parseTier(raw: String?): LicenseTier = when (raw?.uppercase()) {
        "PRO" -> LicenseTier.PRO
        "FREE" -> LicenseTier.FREE
        else -> LicenseTier.STANDARD
    }

    /** Verifikasi key offline (MZX1-...) secara sinkron. */
    fun activate(rawKey: String, nowMs: Long = System.currentTimeMillis()): LicenseResult {
        val result = LicenseVerifier.verify(rawKey, LicenseConfig.PUBLIC_KEY_HEX, deviceId, nowMs)
        if (result.isValid) {
            prefs.edit()
                .putString(KEY_LICENSE, LicenseVerifier.normalize(rawKey))
                .putLong(KEY_LAST_SEEN, nowMs)
                .remove(KEY_ONLINE_ACTIVE)
                .remove(KEY_ONLINE_TIER)
                .remove(KEY_ONLINE_EXPIRY_DAY)
                .remove(KEY_ONLINE_DEVICE_BOUND)
                .apply()
            _state.value = result
        }
        return result
    }

    /**
     * Aktivasi key: mendukung kode pendek online (MZX-XXXX-XXXX) lewat Firestore
     * sekaligus tetap menerima key offline MZX1-... lama.
     */
    suspend fun activateOnlineOrOffline(rawKey: String, nowMs: Long = System.currentTimeMillis()): LicenseResult {
        val shortCode = LicenseVerifier.normalizeShortKey(rawKey)
            ?: return activate(rawKey, nowMs)

        return try {
            val db = Firebase.firestore
            val docRef = db.collection(COLLECTION_LICENSES).document(shortCode)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return LicenseResult.Invalid(LicenseError.KEY_NOT_FOUND)
            }
            val active = snap.getBoolean("active") ?: false
            if (!active) {
                return LicenseResult.Invalid(LicenseError.KEY_REVOKED)
            }
            val tier = parseTier(snap.getString("tier"))
            val allowAllDevices = snap.getBoolean("allowAllDevices") ?: false
            val durationDays = snap.getLong("durationDays") ?: 0L
            val existingDevice = snap.getString("boundDeviceId")
            val today = nowMs / 86_400_000L

            var finalExpiryDay = snap.getLong("expiryDay") ?: 0L
            if (allowAllDevices) {
                if (finalExpiryDay <= 0L) {
                    finalExpiryDay = if (durationDays <= 0L) 0L else today + durationDays
                }
            } else {
                if (!existingDevice.isNullOrBlank() && existingDevice != deviceIdDisplay) {
                    return LicenseResult.Invalid(LicenseError.WRONG_DEVICE)
                }

                if (existingDevice.isNullOrBlank()) {
                    finalExpiryDay = if (durationDays <= 0L) 0L else today + durationDays
                    db.runTransaction { tx ->
                        val fresh = tx.get(docRef)
                        val curBound = fresh.getString("boundDeviceId")
                        if (!curBound.isNullOrBlank() && curBound != deviceIdDisplay) {
                            throw IllegalStateException("WRONG_DEVICE")
                        }
                        if (curBound.isNullOrBlank()) {
                            tx.update(
                                docRef,
                                mapOf(
                                    "boundDeviceId" to deviceIdDisplay,
                                    "expiryDay" to finalExpiryDay,
                                    "claimedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            finalExpiryDay = fresh.getLong("expiryDay") ?: finalExpiryDay
                        }
                    }.await()
                }
            }

            if (finalExpiryDay != 0L && today > finalExpiryDay) {
                return LicenseResult.Invalid(LicenseError.EXPIRED)
            }

            prefs.edit()
                .putString(KEY_LICENSE, shortCode)
                .putBoolean(KEY_ONLINE_ACTIVE, true)
                .putInt(KEY_ONLINE_TIER, tier.code)
                .putLong(KEY_ONLINE_EXPIRY_DAY, finalExpiryDay)
                .putBoolean(KEY_ONLINE_DEVICE_BOUND, !allowAllDevices)
                .putLong(KEY_LAST_SEEN, nowMs)
                .apply()

            val valid = LicenseResult.Valid(
                LicenseInfo(
                    tier = tier,
                    expiryDay = finalExpiryDay,
                    deviceBound = !allowAllDevices,
                    serial = shortCode
                )
            )
            _state.value = valid
            valid
        } catch (c: CancellationException) {
            throw c
        } catch (e: IllegalStateException) {
            if (e.message == "WRONG_DEVICE") LicenseResult.Invalid(LicenseError.WRONG_DEVICE)
            else LicenseResult.Invalid(LicenseError.NETWORK_ERROR)
        } catch (_: Exception) {
            LicenseResult.Invalid(LicenseError.NETWORK_ERROR)
        }
    }

    /** Sinkronisasi status key online dari Firestore (deteksi revoke/kedaluwarsa). */
    suspend fun refreshOnlineIfNeeded(nowMs: Long = System.currentTimeMillis()) {
        val key = storedKey() ?: return
        val shortCode = LicenseVerifier.normalizeShortKey(key) ?: return
        runCatching {
            val snap = Firebase.firestore.collection(COLLECTION_LICENSES).document(shortCode).get().await()
            if (!snap.exists()) {
                prefs.edit().putBoolean(KEY_ONLINE_ACTIVE, false).apply()
                _state.value = LicenseResult.Invalid(LicenseError.KEY_NOT_FOUND)
                return
            }
            val active = snap.getBoolean("active") ?: false
            val allowAllDevices = snap.getBoolean("allowAllDevices") ?: false
            val bound = snap.getString("boundDeviceId")
            if (!active) {
                prefs.edit().putBoolean(KEY_ONLINE_ACTIVE, false).apply()
                _state.value = LicenseResult.Invalid(LicenseError.KEY_REVOKED)
                return
            }
            if (!allowAllDevices && !bound.isNullOrBlank() && bound != deviceIdDisplay) {
                prefs.edit().putBoolean(KEY_ONLINE_ACTIVE, false).apply()
                _state.value = LicenseResult.Invalid(LicenseError.WRONG_DEVICE)
                return
            }
            val tier = parseTier(snap.getString("tier"))
            val docExpiry = snap.getLong("expiryDay") ?: 0L
            val durationDays = snap.getLong("durationDays") ?: 0L
            val expiryDay = if (allowAllDevices && docExpiry == 0L && durationDays > 0L) {
                prefs.getLong(KEY_ONLINE_EXPIRY_DAY, 0L)
            } else {
                docExpiry
            }
            prefs.edit()
                .putBoolean(KEY_ONLINE_ACTIVE, true)
                .putInt(KEY_ONLINE_TIER, tier.code)
                .putLong(KEY_ONLINE_EXPIRY_DAY, expiryDay)
                .putBoolean(KEY_ONLINE_DEVICE_BOUND, !allowAllDevices)
                .putLong(KEY_LAST_SEEN, nowMs)
                .apply()
            check(nowMs)
        }
    }

    fun deactivate() {
        prefs.edit()
            .remove(KEY_LICENSE)
            .remove(KEY_ONLINE_ACTIVE)
            .remove(KEY_ONLINE_TIER)
            .remove(KEY_ONLINE_EXPIRY_DAY)
            .remove(KEY_ONLINE_DEVICE_BOUND)
            .apply()
        _state.value = LicenseResult.Invalid(LicenseError.MISSING)
    }

    private fun computeDeviceId(): ByteArray {
        val androidId = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        val base = if (androidId.isNullOrBlank() || androidId == BROKEN_ANDROID_ID) {
            // Fallback: ID acak yang disimpan (berubah jika data aplikasi dihapus).
            prefs.getString(KEY_FALLBACK_ID, null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString(KEY_FALLBACK_ID, it).apply()
            }
        } else {
            androidId
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("mizzx-prime|$base|${appContext.packageName}".toByteArray(Charsets.UTF_8))
        return digest.copyOfRange(0, 8)
    }

    companion object {
        private const val KEY_LICENSE = "license_key"
        private const val KEY_LAST_SEEN = "last_seen_ms"
        private const val KEY_FALLBACK_ID = "fallback_id"
        private const val KEY_ONLINE_ACTIVE = "online_active"
        private const val KEY_ONLINE_TIER = "online_tier"
        private const val KEY_ONLINE_EXPIRY_DAY = "online_expiry_day"
        private const val KEY_ONLINE_DEVICE_BOUND = "online_device_bound"
        private const val COLLECTION_LICENSES = "licenses"
        private const val BROKEN_ANDROID_ID = "9774d56d682e549c"

        @Volatile private var instance: LicenseManager? = null

        fun get(context: Context): LicenseManager =
            instance ?: synchronized(this) {
                instance ?: LicenseManager(context).also { instance = it }
            }
    }
}
