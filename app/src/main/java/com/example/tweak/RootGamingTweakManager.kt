package com.example.tweak

import kotlinx.serialization.Serializable

@Serializable
data class RootGamingProfile(
    val enabled: Boolean = false,
    val useResetprop: Boolean = false,
    val legacyDownscaleScale: Float = 1.0f,
    val gpuBoost: Boolean = true,
    val cpuUclampBoost: Boolean = true,
    val processPriority: Boolean = true,
    val bypassCharging: Boolean = false,
    val smartThermal: Boolean = false,
    val touchGameMode: Boolean = false
)

enum class RootGamingPreset(val label: String, val desc: String) {
    AMAN("Harian Aman", "Prioritas game & CPU tanpa ubah suhu atau charging."),
    PUSH_RANK("Push Rank", "Boost GPU Adreno/Mali, CPU, sentuhan, & bypass charging."),
    MAKSIMAL("Maksimal", "Semua fitur aktif termasuk Smart Thermal (auto-aman 44.5°C).")
}

object RootGamingTweakManager {

    private val PACKAGE_NAME_REGEX = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*$")

    fun applyPreset(current: RootGamingProfile, preset: RootGamingPreset): RootGamingProfile =
        when (preset) {
            RootGamingPreset.AMAN -> current.copy(
                gpuBoost = false,
                cpuUclampBoost = true,
                processPriority = true,
                bypassCharging = false,
                smartThermal = false,
                touchGameMode = false
            )
            RootGamingPreset.PUSH_RANK -> current.copy(
                gpuBoost = true,
                cpuUclampBoost = true,
                processPriority = true,
                bypassCharging = true,
                smartThermal = false,
                touchGameMode = true
            )
            RootGamingPreset.MAKSIMAL -> current.copy(
                gpuBoost = true,
                cpuUclampBoost = true,
                processPriority = true,
                bypassCharging = true,
                smartThermal = true,
                touchGameMode = true
            )
        }

    /**
     * Membungkus perintah `setprop` dengan `resetprop` bila tersedia (Magisk / KernelSU)
     * agar properti grafis/tekstur tetap tembus di ROM yang membatasi `setprop`.
     */
    fun wrapSetpropWithResetprop(commands: List<String>): List<String> =
        commands.map { cmd ->
            if (cmd.startsWith("setprop ")) {
                val rest = cmd.removePrefix("setprop ").trim()
                "if command -v resetprop >/dev/null 2>&1; then resetprop $rest; else setprop $rest; fi"
            } else {
                cmd
            }
        }

    /** Skrip root yang dijalankan sebelum game dibuka lewat GAME PRIME. */
    fun buildApplyScript(profile: RootGamingProfile, packageName: String): String {
        if (!profile.enabled) return ""
        val lines = mutableListOf<String>()

        if (profile.legacyDownscaleScale < 1.0f) {
            val scalePct = (profile.legacyDownscaleScale * 100).toInt().coerceIn(50, 95)
            lines += """
                PHYS=${'$'}(wm size 2>/dev/null | grep -oE '[0-9]+x[0-9]+' | head -n1)
                if [ -n "${'$'}PHYS" ]; then
                  W=${'$'}(echo "${'$'}PHYS" | cut -dx -f1)
                  H=${'$'}(echo "${'$'}PHYS" | cut -dx -f2)
                  NW=${'$'}(( W * $scalePct / 100 ))
                  NH=${'$'}(( H * $scalePct / 100 ))
                  wm size "${'$'}{NW}x${'$'}{NH}" >/dev/null 2>&1 || true
                fi
            """.trimIndent()
        }

        if (profile.gpuBoost) {
            lines += """
                if [ -w /sys/class/kgsl/kgsl-3d0/devfreq/governor ]; then
                  echo performance > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true
                fi
                for d in /sys/class/devfreq/*mali* /sys/class/devfreq/*gpu*; do
                  if [ -w "${'$'}d/governor" ]; then
                    echo performance > "${'$'}d/governor" 2>/dev/null || true
                  fi
                  if [ -r "${'$'}d/max_freq" ] && [ -w "${'$'}d/min_freq" ]; then
                    cat "${'$'}d/max_freq" > "${'$'}d/min_freq" 2>/dev/null || true
                  fi
                done
                if [ -w /proc/gpufreq/gpufreq_opp_freq ]; then
                  echo 0 > /proc/gpufreq/gpufreq_opp_freq 2>/dev/null || true
                fi
            """.trimIndent()
        }

        if (profile.cpuUclampBoost) {
            lines += """
                if [ -w /dev/cpuctl/top-app/cpu.uclamp.min ]; then
                  echo 35 > /dev/cpuctl/top-app/cpu.uclamp.min 2>/dev/null || true
                fi
                if [ -w /dev/stune/top-app/schedtune.boost ]; then
                  echo 20 > /dev/stune/top-app/schedtune.boost 2>/dev/null || true
                fi
            """.trimIndent()
        }

        if (profile.touchGameMode) {
            lines += """
                for n in /proc/touchpanel/game_switch_enable /sys/class/touch/touch_dev/bump_sample_rate /sys/devices/virtual/touch/tp_dev/game_mode; do
                  if [ -w "${'$'}n" ]; then echo 1 > "${'$'}n" 2>/dev/null || true; fi
                done
            """.trimIndent()
        }

        if (profile.bypassCharging) {
            lines += """
                if [ -w /sys/class/power_supply/battery/input_suspend ]; then
                  echo 1 > /sys/class/power_supply/battery/input_suspend 2>/dev/null || true
                elif [ -w /sys/class/power_supply/battery/charging_enabled ]; then
                  echo 0 > /sys/class/power_supply/battery/charging_enabled 2>/dev/null || true
                elif [ -w /sys/class/power_supply/battery/battery_charging_enabled ]; then
                  echo 0 > /sys/class/power_supply/battery/battery_charging_enabled 2>/dev/null || true
                fi
            """.trimIndent()
        }

        if (profile.smartThermal) {
            lines += "cmd thermalservice override-status 0 >/dev/null 2>&1 || true"
        }

        if (profile.processPriority && PACKAGE_NAME_REGEX.matches(packageName)) {
            lines += buildProcessBoostScript(packageName)
        }

        return lines.joinToString("\n")
    }

    /** Menaikkan prioritas CPU/I/O & melindungi PID game dari LMKD setelah game berjalan. */
    fun buildProcessBoostScript(packageName: String): String {
        if (!PACKAGE_NAME_REGEX.matches(packageName)) return ""
        return """
            GPID=${'$'}(pidof "$packageName" 2>/dev/null | awk '{print $1}')
            if [ -n "${'$'}GPID" ]; then
              renice -n -10 -p "${'$'}GPID" 2>/dev/null || true
              ionice -c 2 -n 0 -p "${'$'}GPID" 2>/dev/null || true
              if [ -w "/proc/${'$'}GPID/oom_score_adj" ]; then
                echo -800 > "/proc/${'$'}GPID/oom_score_adj" 2>/dev/null || true
              fi
            fi
        """.trimIndent()
    }

    /** Mengembalikan seluruh setelan root ke kondisi normal saat sesi GAME PRIME ditutup. */
    fun buildRestoreScript(profile: RootGamingProfile): String {
        val lines = mutableListOf<String>()

        if (profile.legacyDownscaleScale < 1.0f) {
            lines += "wm size reset >/dev/null 2>&1 || true"
        }

        if (profile.gpuBoost) {
            lines += """
                if [ -w /sys/class/kgsl/kgsl-3d0/devfreq/governor ]; then
                  echo msm-adreno-tz > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true
                fi
                for d in /sys/class/devfreq/*mali* /sys/class/devfreq/*gpu*; do
                  if [ -w "${'$'}d/governor" ]; then
                    echo simple_ondemand > "${'$'}d/governor" 2>/dev/null || true
                  fi
                  if [ -w "${'$'}d/min_freq" ]; then
                    echo 0 > "${'$'}d/min_freq" 2>/dev/null || true
                  fi
                done
                if [ -w /proc/gpufreq/gpufreq_opp_freq ]; then
                  echo 0 > /proc/gpufreq/gpufreq_opp_freq 2>/dev/null || true
                fi
            """.trimIndent()
        }

        if (profile.cpuUclampBoost) {
            lines += """
                if [ -w /dev/cpuctl/top-app/cpu.uclamp.min ]; then
                  echo 0 > /dev/cpuctl/top-app/cpu.uclamp.min 2>/dev/null || true
                fi
                if [ -w /dev/stune/top-app/schedtune.boost ]; then
                  echo 0 > /dev/stune/top-app/schedtune.boost 2>/dev/null || true
                fi
            """.trimIndent()
        }

        if (profile.touchGameMode) {
            lines += """
                for n in /proc/touchpanel/game_switch_enable /sys/class/touch/touch_dev/bump_sample_rate /sys/devices/virtual/touch/tp_dev/game_mode; do
                  if [ -w "${'$'}n" ]; then echo 0 > "${'$'}n" 2>/dev/null || true; fi
                done
            """.trimIndent()
        }

        if (profile.bypassCharging) {
            lines += """
                if [ -w /sys/class/power_supply/battery/input_suspend ]; then
                  echo 0 > /sys/class/power_supply/battery/input_suspend 2>/dev/null || true
                elif [ -w /sys/class/power_supply/battery/charging_enabled ]; then
                  echo 1 > /sys/class/power_supply/battery/charging_enabled 2>/dev/null || true
                elif [ -w /sys/class/power_supply/battery/battery_charging_enabled ]; then
                  echo 1 > /sys/class/power_supply/battery/battery_charging_enabled 2>/dev/null || true
                fi
            """.trimIndent()
        }

        if (profile.smartThermal) {
            lines += buildThermalSafeResetScript()
        }

        return lines.joinToString("\n")
    }

    fun buildThermalSafeResetScript(): String =
        "cmd thermalservice reset >/dev/null 2>&1 || true"
}
