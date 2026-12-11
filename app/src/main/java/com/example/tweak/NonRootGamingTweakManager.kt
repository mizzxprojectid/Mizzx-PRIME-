package com.example.tweak

import kotlinx.serialization.Serializable

@Serializable
data class NonRootGamingProfile(
    val enabled: Boolean = false,
    val wifiLowLatency: Boolean = true,
    val disablePowerSaver: Boolean = true,
    val hibernateApps: Boolean = false,
    val hibernatedPackages: Set<String> = emptySet(),
    val speedProfileCompile: Boolean = false
)

enum class NonRootPreset(val label: String, val desc: String) {
    SEIMBANG("Seimbang", "Anti-ping spike & matikan penghemat baterai saat main."),
    ANTI_LAG("Anti-Lag Penuh", "Tambah auto-hibernasi aplikasi berat agar RAM & CPU lega.")
}

object NonRootGamingTweakManager {

    private val PACKAGE_NAME_REGEX = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*$")

    fun sanitizePackages(packages: Iterable<String>): List<String> =
        packages.map { it.trim() }
            .filter { it.isNotEmpty() && PACKAGE_NAME_REGEX.matches(it) }
            .distinct()

    fun applyPreset(current: NonRootGamingProfile, preset: NonRootPreset): NonRootGamingProfile =
        when (preset) {
            NonRootPreset.SEIMBANG -> current.copy(
                wifiLowLatency = true,
                disablePowerSaver = true,
                hibernateApps = false
            )
            NonRootPreset.ANTI_LAG -> current.copy(
                wifiLowLatency = true,
                disablePowerSaver = true,
                hibernateApps = true
            )
        }

    /** Skrip non-root (Shizuku/ADB) yang dijalankan sebelum game dibuka lewat GAME PRIME. */
    fun buildApplyScript(profile: NonRootGamingProfile, gamePackage: String): String {
        if (!profile.enabled) return ""
        val lines = mutableListOf<String>()
        val safeGame = gamePackage.trim().takeIf { PACKAGE_NAME_REGEX.matches(it) }

        if (profile.wifiLowLatency) {
            lines += "cmd wifi force-low-latency-mode enabled >/dev/null 2>&1 || true"
            lines += "settings put global wifi_scan_throttle_enabled 0 >/dev/null 2>&1 || true"
            if (safeGame != null) {
                lines += "dumpsys deviceidle whitelist +$safeGame >/dev/null 2>&1 || true"
            }
        }

        if (profile.disablePowerSaver) {
            lines += "settings put global low_power 0 >/dev/null 2>&1 || true"
            lines += "cmd power set-adaptive-power-saver-enabled false >/dev/null 2>&1 || true"
        }

        if (profile.hibernateApps) {
            val targets = sanitizePackages(profile.hibernatedPackages).filter { it != safeGame }
            for (pkg in targets) {
                lines += "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore >/dev/null 2>&1 || true"
                lines += "am set-standby-bucket $pkg restricted >/dev/null 2>&1 || true"
            }
        }

        return lines.joinToString("\n")
    }

    /** Mengembalikan setelan non-root ke kondisi semula saat sesi GAME PRIME ditutup. */
    fun buildRestoreScript(profile: NonRootGamingProfile, gamePackage: String): String {
        val lines = mutableListOf<String>()
        val safeGame = gamePackage.trim().takeIf { PACKAGE_NAME_REGEX.matches(it) }

        if (profile.wifiLowLatency) {
            lines += "cmd wifi force-low-latency-mode disabled >/dev/null 2>&1 || true"
            lines += "settings delete global wifi_scan_throttle_enabled >/dev/null 2>&1 || true"
            if (safeGame != null) {
                lines += "dumpsys deviceidle whitelist -$safeGame >/dev/null 2>&1 || true"
            }
        }

        if (profile.disablePowerSaver) {
            lines += "cmd power set-adaptive-power-saver-enabled true >/dev/null 2>&1 || true"
        }

        if (profile.hibernateApps) {
            val targets = sanitizePackages(profile.hibernatedPackages).filter { it != safeGame }
            for (pkg in targets) {
                lines += "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1 || true"
                lines += "am set-standby-bucket $pkg active >/dev/null 2>&1 || true"
            }
        }

        return lines.joinToString("\n")
    }

    /** Skrip Optimasi Cepat 1-Tap: bersihkan proses latar belakang & cache (+ compile ringan bila aktif). */
    fun buildQuickOptimizeScript(profile: NonRootGamingProfile, gamePackage: String?): String {
        val lines = mutableListOf(
            "am kill-all >/dev/null 2>&1 || true",
            "pm trim-caches 512M >/dev/null 2>&1 || true"
        )
        val safeGame = gamePackage?.trim()?.takeIf { PACKAGE_NAME_REGEX.matches(it) }
        if (profile.speedProfileCompile && safeGame != null) {
            lines += "cmd package compile -m speed-profile -f $safeGame >/dev/null 2>&1 || true"
        }
        return lines.joinToString("\n")
    }
}
