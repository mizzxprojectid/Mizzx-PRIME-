package com.example.gamespace

import android.content.Context
import com.example.ffsensi.model.SensitivityRecommendation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Pengaturan tampilan overlay game (disimpan di SharedPreferences "gs1"). */
data class OverlayConfig(
    val showFps: Boolean = true,
    val showCpu: Boolean = true,
    val showGpu: Boolean = true,
    val showRam: Boolean = true,
    val showTemp: Boolean = false,
    val showBattery: Boolean = false,
    val showPing: Boolean = true,
    val textSizeSp: Int = 11,
    val opacityPercent: Int = 90
)

/** Profil otomatis lengkap per game (aktif saat overlay game dimulai). */
data class GameAutoProfile(
    val enabled: Boolean = false,
    val autoCrosshair: Boolean = false,
    val crosshairStyle: Int = 1,
    val crosshairColor: String = "#00FF88",
    val targetHz: String = "default",
    val touchBoost: Boolean = false,
    val focusAntiNotif: Boolean = false,
    val coolDownMode: Boolean = false
)

/** Pengaturan crosshair overlay di tengah layar (0 = Titik, 1 = Plus, 2 = Lingkar, 3 = Silang, 4 = T-Aim). */
data class CrosshairConfig(
    val enabled: Boolean = false,
    val style: Int = 1,
    val colorHex: String = "#00FF88",
    val sizeDp: Int = 18,
    val thicknessDp: Int = 2,
    val gapDp: Int = 3,
    val opacityPct: Int = 95,
    val outlineEnabled: Boolean = true,
    val offsetX: Int = 0,
    val offsetY: Int = 0
)

/** Skrip .sh yang dilampirkan ke satu game. */
data class GameScript(val name: String, val content: String)

/** Satu titik data pemantauan langsung (untuk grafik di dashboard). */
data class LiveSample(val fps: Int, val cpu: Int?, val tempC: Float)

/** Data pemantauan langsung yang diisi oleh [OverlayService] dan dibaca dashboard (satu proses). */
object PrimeLive {
    private val _samples = MutableStateFlow<List<LiveSample>>(emptyList())
    val samples: StateFlow<List<LiveSample>> = _samples.asStateFlow()

    fun push(sample: LiveSample) {
        _samples.value = (_samples.value + sample).takeLast(60)
    }

    fun clear() {
        _samples.value = emptyList()
    }
}

data class WeeklyStats(val totalSec: Long, val sessions: Int, val topGame: String?)

object PrimeStore {
    private const val PREFS = "gs1"
    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---------- Overlay ----------
    fun loadOverlayConfig(ctx: Context): OverlayConfig {
        val p = prefs(ctx)
        val d = OverlayConfig()
        return OverlayConfig(
            showFps = p.getBoolean("ov_fps", d.showFps),
            showCpu = p.getBoolean("ov_cpu", d.showCpu),
            showGpu = p.getBoolean("ov_gpu", d.showGpu),
            showRam = p.getBoolean("ov_ram", d.showRam),
            showTemp = p.getBoolean("ov_temp", d.showTemp),
            showBattery = p.getBoolean("ov_batt", d.showBattery),
            showPing = p.getBoolean("ov_ping", d.showPing),
            textSizeSp = p.getInt("ov_size", d.textSizeSp).coerceIn(9, 16),
            opacityPercent = p.getInt("ov_opacity", d.opacityPercent).coerceIn(40, 100)
        )
    }

    fun saveOverlayConfig(ctx: Context, c: OverlayConfig) {
        prefs(ctx).edit()
            .putBoolean("ov_fps", c.showFps)
            .putBoolean("ov_cpu", c.showCpu)
            .putBoolean("ov_gpu", c.showGpu)
            .putBoolean("ov_ram", c.showRam)
            .putBoolean("ov_temp", c.showTemp)
            .putBoolean("ov_batt", c.showBattery)
            .putBoolean("ov_ping", c.showPing)
            .putInt("ov_size", c.textSizeSp)
            .putInt("ov_opacity", c.opacityPercent)
            .apply()
    }

    // ---------- Game favorit ----------
    fun pins(ctx: Context): Set<String> = prefs(ctx).getStringSet("pins", emptySet())?.toSet() ?: emptySet()

    fun setPinned(ctx: Context, pkg: String, pinned: Boolean): Set<String> {
        val next = pins(ctx).toMutableSet().apply { if (pinned) add(pkg) else remove(pkg) }
        prefs(ctx).edit().putStringSet("pins", next).apply()
        return next
    }

    // ---------- Game tambahan manual ----------
    fun customGames(ctx: Context): Set<String> =
        prefs(ctx).getStringSet("custom_games", emptySet())?.toSet() ?: emptySet()

    fun setCustomGame(ctx: Context, pkg: String, added: Boolean): Set<String> {
        val next = customGames(ctx).toMutableSet().apply { if (added) add(pkg) else remove(pkg) }
        prefs(ctx).edit().putStringSet("custom_games", next).apply()
        return next
    }

    // ---------- Skrip per game ----------
    fun gameScript(ctx: Context, pkg: String): GameScript? {
        val p = prefs(ctx)
        val content = p.getString("gscript:$pkg", null) ?: return null
        return GameScript(p.getString("gscript_name:$pkg", "skrip.sh") ?: "skrip.sh", content)
    }

    fun setGameScript(ctx: Context, pkg: String, name: String, content: String) {
        prefs(ctx).edit().putString("gscript:$pkg", content).putString("gscript_name:$pkg", name).apply()
    }

    fun clearGameScript(ctx: Context, pkg: String) {
        prefs(ctx).edit().remove("gscript:$pkg").remove("gscript_name:$pkg").apply()
    }

    // ---------- Skala Animasi & Tekstur Pixel per game ----------
    fun animScale(ctx: Context, pkg: String): String =
        prefs(ctx).getString("anim_scale:$pkg", "1.0") ?: "1.0"

    fun setAnimScale(ctx: Context, pkg: String, scale: String) {
        prefs(ctx).edit().putString("anim_scale:$pkg", scale).apply()
    }

    fun pixelScale(ctx: Context, pkg: String): String =
        prefs(ctx).getString("pixel_scale:$pkg", "1.0") ?: "1.0"

    fun setPixelScale(ctx: Context, pkg: String, scale: String) {
        prefs(ctx).edit().putString("pixel_scale:$pkg", scale).apply()
    }

    // ---------- Smooth UI per game ----------
    fun smoothUi(ctx: Context, pkg: String): Boolean =
        prefs(ctx).getBoolean("smooth_ui:$pkg", false)

    fun setSmoothUi(ctx: Context, pkg: String, enabled: Boolean) {
        prefs(ctx).edit().putBoolean("smooth_ui:$pkg", enabled).apply()
    }

    // ---------- Whitelist RAM Boost & Keep Screen On ----------
    fun ramWhitelist(ctx: Context): Set<String> =
        prefs(ctx).getStringSet("ram_whitelist", emptySet())?.toSet() ?: emptySet()

    fun setRamWhitelisted(ctx: Context, pkg: String, whitelisted: Boolean): Set<String> {
        val next = ramWhitelist(ctx).toMutableSet().apply { if (whitelisted) add(pkg) else remove(pkg) }
        prefs(ctx).edit().putStringSet("ram_whitelist", next).apply()
        return next
    }

    fun keepScreenOn(ctx: Context, pkg: String): Boolean =
        prefs(ctx).getBoolean("keep_on:$pkg", false)

    fun setKeepScreenOn(ctx: Context, pkg: String, enabled: Boolean) {
        prefs(ctx).edit().putBoolean("keep_on:$pkg", enabled).apply()
    }

    // ---------- Crosshair Overlay ----------
    fun loadCrosshairConfig(ctx: Context): CrosshairConfig {
        val p = prefs(ctx)
        val d = CrosshairConfig()
        return CrosshairConfig(
            enabled = p.getBoolean("ch_on", d.enabled),
            style = p.getInt("ch_style", d.style).coerceIn(0, 4),
            colorHex = p.getString("ch_color", d.colorHex) ?: d.colorHex,
            sizeDp = p.getInt("ch_size", d.sizeDp).coerceIn(10, 36),
            thicknessDp = p.getInt("ch_thick", d.thicknessDp).coerceIn(1, 4),
            gapDp = p.getInt("ch_gap", d.gapDp).coerceIn(0, 8),
            opacityPct = p.getInt("ch_alpha", d.opacityPct).coerceIn(35, 100),
            outlineEnabled = p.getBoolean("ch_outline", d.outlineEnabled),
            offsetX = p.getInt("ch_ox", d.offsetX).coerceIn(-24, 24),
            offsetY = p.getInt("ch_oy", d.offsetY).coerceIn(-24, 24)
        )
    }

    fun saveCrosshairConfig(ctx: Context, c: CrosshairConfig) {
        prefs(ctx).edit()
            .putBoolean("ch_on", c.enabled)
            .putInt("ch_style", c.style.coerceIn(0, 4))
            .putString("ch_color", c.colorHex)
            .putInt("ch_size", c.sizeDp.coerceIn(10, 36))
            .putInt("ch_thick", c.thicknessDp.coerceIn(1, 4))
            .putInt("ch_gap", c.gapDp.coerceIn(0, 8))
            .putInt("ch_alpha", c.opacityPct.coerceIn(35, 100))
            .putBoolean("ch_outline", c.outlineEnabled)
            .putInt("ch_ox", c.offsetX.coerceIn(-24, 24))
            .putInt("ch_oy", c.offsetY.coerceIn(-24, 24))
            .apply()
    }

    // ---------- Refresh Rate, Kecerahan & DNS per game ----------
    fun refreshRate(ctx: Context, pkg: String): String =
        prefs(ctx).getString("hz:$pkg", "default") ?: "default"

    fun setRefreshRate(ctx: Context, pkg: String, hz: String) {
        prefs(ctx).edit().putString("hz:$pkg", hz).apply()
    }

    fun brightnessPercent(ctx: Context, pkg: String): Int =
        prefs(ctx).getInt("bright:$pkg", -1)

    fun setBrightnessPercent(ctx: Context, pkg: String, pct: Int) {
        prefs(ctx).edit().putInt("bright:$pkg", pct).apply()
    }

    fun dnsPreset(ctx: Context, pkg: String): String =
        prefs(ctx).getString("dns:$pkg", "default") ?: "default"

    fun setDnsPreset(ctx: Context, pkg: String, preset: String) {
        prefs(ctx).edit().putString("dns:$pkg", preset).apply()
    }

    fun dpiScale(ctx: Context, pkg: String): String =
        prefs(ctx).getString("dpi:$pkg", "default") ?: "default"

    fun setDpiScale(ctx: Context, pkg: String, dp: String) {
        prefs(ctx).edit().putString("dpi:$pkg", dp).apply()
    }

    // ---------- Sensitivitas Free Fire ----------
    fun saveSensi(ctx: Context, pkg: String, rec: SensitivityRecommendation) {
        runCatching { prefs(ctx).edit().putString("sensi:$pkg", json.encodeToString(rec)).apply() }
    }

    fun loadSensi(ctx: Context, pkg: String): SensitivityRecommendation? =
        runCatching {
            prefs(ctx).getString("sensi:$pkg", null)?.let { json.decodeFromString<SensitivityRecommendation>(it) }
        }.getOrNull()

    fun loadGameAutoProfile(ctx: Context, pkg: String): GameAutoProfile {
        val p = prefs(ctx)
        return GameAutoProfile(
            enabled = p.getBoolean("ap_on:$pkg", false),
            autoCrosshair = p.getBoolean("ap_ch:$pkg", false),
            crosshairStyle = p.getInt("ap_ch_style:$pkg", 1).coerceIn(0, 4),
            crosshairColor = p.getString("ap_ch_color:$pkg", "#00FF88") ?: "#00FF88",
            targetHz = p.getString("ap_hz:$pkg", "default") ?: "default",
            touchBoost = p.getBoolean("ap_touch:$pkg", false),
            focusAntiNotif = p.getBoolean("ap_focus:$pkg", false),
            coolDownMode = p.getBoolean("ap_cool:$pkg", false)
        )
    }

    fun saveGameAutoProfile(ctx: Context, pkg: String, c: GameAutoProfile) {
        prefs(ctx).edit()
            .putBoolean("ap_on:$pkg", c.enabled)
            .putBoolean("ap_ch:$pkg", c.autoCrosshair)
            .putInt("ap_ch_style:$pkg", c.crosshairStyle.coerceIn(0, 4))
            .putString("ap_ch_color:$pkg", c.crosshairColor)
            .putString("ap_hz:$pkg", c.targetHz)
            .putBoolean("ap_touch:$pkg", c.touchBoost)
            .putBoolean("ap_focus:$pkg", c.focusAntiNotif)
            .putBoolean("ap_cool:$pkg", c.coolDownMode)
            .apply()
    }

    // ---------- Riwayat sesi ----------
    fun loadSessions(ctx: Context): List<SessionRecord> =
        runCatching {
            prefs(ctx).getString("history", null)?.let { json.decodeFromString<List<SessionRecord>>(it) }
        }.getOrNull() ?: emptyList()

    fun saveSessions(ctx: Context, list: List<SessionRecord>) {
        runCatching { prefs(ctx).edit().putString("history", json.encodeToString(list)).apply() }
    }

    /** Dipanggil saat overlay berhenti: mengisi durasi, rata-rata FPS dan suhu tertinggi sesi. */
    fun finishSession(ctx: Context, timestamp: Long, durationSec: Int, avgFps: Int, maxTempC: Int) {
        val list = loadSessions(ctx)
        if (list.none { it.timestamp == timestamp }) return
        saveSessions(
            ctx,
            list.map {
                if (it.timestamp == timestamp) it.copy(durationSec = durationSec, avgFps = avgFps, maxTemp = maxTempC) else it
            }
        )
    }

    fun weeklyStats(sessions: List<SessionRecord>, now: Long = System.currentTimeMillis()): WeeklyStats {
        val weekAgo = now - 7L * 24 * 60 * 60 * 1000
        val recent = sessions.filter { it.timestamp >= weekAgo }
        val top = recent.groupBy { it.gameName }
            .maxByOrNull { (_, v) -> v.sumOf { it.durationSec.toLong() } * 1000 + v.size }
            ?.key
        return WeeklyStats(recent.sumOf { it.durationSec.toLong() }, recent.size, top)
    }
}