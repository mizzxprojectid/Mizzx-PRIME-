package com.example.gamespace

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

const val MAXE = 10
const val REFILL_COOLDOWN_MS = 60_000L

/**
 * Energi untuk pengguna tier Free.
 *
 * Perubahan dari versi lama:
 *  - Jeda isi ulang memakai SystemClock.elapsedRealtime(), jadi mengubah jam HP tidak berpengaruh.
 *  - Data disimpan di file "energy_v2" (dikecualikan dari backup) dan ditandatangani HMAC-SHA256
 *    dengan kunci Android Keystore. Mengedit XML langsung membuat tanda tangan tidak cocok,
 *    energi di-reset ke 0.
 *  - Clear Data tidak lagi mengisi penuh: kalau kunci Keystore masih ada tapi data hilang,
 *    energi mulai dari 0 (best effort, lihat catatan di README patch).
 *  - add() menolak isi ulang selama jeda masih berjalan, di layar mana pun.
 *
 * API publik (e, cooldownSec, sync, spend, add) tetap sama.
 */
class EnergyManager(ctx: Context) {
    private val app = ctx.applicationContext
    private val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var e by mutableIntStateOf(MAXE); private set
    var cooldownSec by mutableIntStateOf(0); private set

    init {
        sync()
    }

    fun sync() {
        val s = load()
        e = s.energy
        cooldownSec = cooldownFor(s.lastRefillRt)
    }

    fun spend(): Boolean {
        val s = load()
        if (s.energy < 1) {
            sync()
            return false
        }
        write(s.copy(energy = s.energy - 1))
        sync()
        return true
    }

    /** @return true jika energi ditambahkan, false jika masih dalam jeda isi ulang. */
    fun add(amount: Int = 1): Boolean {
        val s = load()
        if (cooldownFor(s.lastRefillRt) > 0) {
            sync()
            return false
        }
        write(State(minOf(MAXE, s.energy + amount), SystemClock.elapsedRealtime()))
        sync()
        return true
    }

    // ---------------------------------------------------------------- internal

    private data class State(val energy: Int, val lastRefillRt: Long)

    private fun cooldownFor(lastRt: Long): Int {
        if (lastRt <= 0L) return 0
        val now = SystemClock.elapsedRealtime()
        if (lastRt > now) return 0 // HP sudah reboot sejak isi ulang terakhir
        val remMs = (lastRt + REFILL_COOLDOWN_MS) - now
        return if (remMs <= 0L) 0 else ((remMs + 999L) / 1000L).toInt().coerceIn(0, 60)
    }

    private fun load(): State {
        if (!p.contains(K_E)) return initialState()
        val energy = p.getInt(K_E, 0).coerceIn(0, MAXE)
        val last = p.getLong(K_LAST, 0L)
        val expected = EnergySigner.sign(payload(energy, last))
        // expected == null berarti Keystore tidak tersedia di perangkat ini: lewati verifikasi.
        if (expected != null && p.getString(K_SIG, null) != expected) {
            return State(0, 0L).also { write(it) }
        }
        return State(energy, last)
    }

    private fun initialState(): State {
        val keyExisted = EnergySigner.hasKey()
        val legacy = app.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        val start = when {
            // Migrasi dari versi lama (energi tersimpan di "gs1").
            legacy.contains(LEGACY_E) -> legacy.getInt(LEGACY_E, MAXE).coerceIn(0, MAXE)
            // Kunci ada tapi data hilang = data aplikasi pernah dihapus.
            keyExisted -> 0
            // Instalasi baru.
            else -> MAXE
        }
        legacy.edit().remove(LEGACY_E).remove(LEGACY_LAST).apply()
        return State(start, 0L).also { write(it) }
    }

    private fun write(s: State) {
        p.edit()
            .putInt(K_E, s.energy)
            .putLong(K_LAST, s.lastRefillRt)
            .putString(K_SIG, EnergySigner.sign(payload(s.energy, s.lastRefillRt)))
            .apply()
    }

    private fun payload(energy: Int, last: Long) = "v2|$energy|$last"

    private companion object {
        const val PREFS = "energy_v2" // nama ini juga ada di backup_rules.xml & data_extraction_rules.xml
        const val K_E = "e"
        const val K_LAST = "last_refill_rt"
        const val K_SIG = "sig"
        const val LEGACY_PREFS = "gs1"
        const val LEGACY_E = "e"
        const val LEGACY_LAST = "last_refill_ms"
    }
}

private object EnergySigner {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "prime_energy_hmac"

    private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    fun hasKey(): Boolean = runCatching { keyStore().containsAlias(ALIAS) }.getOrDefault(false)

    private fun key(): SecretKey? = runCatching {
        val ks = keyStore()
        (ks.getKey(ALIAS, null) as? SecretKey) ?: run {
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, PROVIDER)
            gen.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN).build())
            gen.generateKey()
        }
    }.getOrNull()

    /** Tanda tangan hex, atau null bila Keystore tidak bisa dipakai. */
    fun sign(data: String): String? = runCatching {
        val k = key() ?: return null
        val mac = Mac.getInstance("HmacSHA256").apply { init(k) }
        mac.doFinal(data.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }.getOrNull()
}
