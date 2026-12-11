package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adb.ShellStreamEvent
import com.example.gamespace.InstalledGameApp
import com.example.gamespace.OverlayShell
import com.example.gamespace.RootAccessManager
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeCard
import kotlinx.coroutines.launch

@Composable
fun ProBoostEngineCard(
    targetPackages: Set<String>,
    installedApps: List<InstalledGameApp> = emptyList(),
    onToggleTargetPackage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val goldAccent = Color(0xFFF4B860)
    val emeraldAccent = Color(0xFF1EE6A3)

    var selectedScale by remember { mutableStateOf("0.85") }
    var selectedFps by remember { mutableStateOf("60") }
    var isRunning by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("PRO Engine siap • Mendukung Root (LV 3) & Shizuku/ADB.") }

    fun execPro(label: String, scriptBuilder: (hasRoot: Boolean, targets: List<String>) -> String) {
        if (isRunning) return
        isRunning = true
        statusText = "Menjalankan $label..."
        scope.launch {
            val sh = OverlayShell(context)
            try {
                sh.ensureRootChecked()
                val hasRoot = RootAccessManager.isRootActive(context) && sh.hasRoot
                if (!sh.isPrivileged() && !hasRoot) {
                    statusText = "$label butuh Root (LV 3) atau Shizuku/ADB aktif."
                    return@launch
                }

                // Kill background non-target apps via ActivityManager first
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                var killed = 0
                am.runningAppProcesses?.forEach { proc ->
                    val pkg = proc.pkgList?.firstOrNull() ?: return@forEach
                    if (pkg != context.packageName && pkg !in targetPackages && !pkg.startsWith("com.android.")) {
                        runCatching { am.killBackgroundProcesses(pkg); killed++ }
                    }
                }

                val cmd = scriptBuilder(hasRoot, targetPackages.toList())
                var exitCode = -1
                sh.runScript(cmd).collect { ev ->
                    if (ev is ShellStreamEvent.Completed) exitCode = ev.exitCode
                }
                statusText = "✓ $label selesai (${sh.modeLabel()}, $killed proses dibersihkan, exit=$exitCode)."
            } finally {
                sh.dispose()
                isRunning = false
            }
        }
    }

    PrimeCard(modifier = modifier.fillMaxWidth(), accent = goldAccent) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRO Boost Engine",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Kontrol penuh GPU Scale, FPS Cap, App Freezer & Kernel Root.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = goldAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "TIER PRO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    modifier = Modifier.padding(10.dp)
                )
            }

            // 1. 1-Tap PRO Full Boost
            Button(
                onClick = {
                    execPro("PRO Full Boost") { hasRoot, targets ->
                        buildString {
                            appendLine("am kill-all >/dev/null 2>&1 || true")
                            appendLine("pm trim-caches 999G >/dev/null 2>&1 || true")
                            appendLine("cmd power set-fixed-performance-mode-enabled true 2>/dev/null || true")
                            appendLine("settings put global activity_manager_constants max_cached_processes=3 >/dev/null 2>&1 || true")
                            appendLine("settings put global window_animation_scale 0.0 >/dev/null 2>&1 || true")
                            appendLine("settings put global transition_animation_scale 0.0 >/dev/null 2>&1 || true")
                            appendLine("settings put global animator_duration_scale 0.0 >/dev/null 2>&1 || true")
                            appendLine("settings put system pointer_speed 6 >/dev/null 2>&1 || true")
                            targets.forEach { pkg ->
                                appendLine("cmd game mode performance $pkg >/dev/null 2>&1 || true")
                                appendLine("cmd package compile -m speed-profile -f $pkg >/dev/null 2>&1 || true")
                            }
                            if (hasRoot) {
                                appendLine("sync")
                                appendLine("[ -w /proc/sys/vm/drop_caches ] && echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true")
                                appendLine("[ -w /proc/sys/vm/swappiness ] && echo 10 > /proc/sys/vm/swappiness 2>/dev/null || true")
                                appendLine("for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do [ -w \"\$g\" ] && echo performance > \"\$g\" 2>/dev/null; done")
                                appendLine("[ -w /sys/class/kgsl/kgsl-3d0/devfreq/governor ] && echo performance > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true")
                                appendLine("for q in /sys/block/*/queue/read_ahead_kb; do [ -w \"\$q\" ] && echo 2048 > \"\$q\" 2>/dev/null; done")
                            }
                        }
                    }
                },
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = goldAccent,
                    contentColor = Color(0xFF1A1204)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("PRO Full Boost (RAM + ART + Kernel)", fontWeight = FontWeight.Bold)
            }

            // 2. Pilih Game Target Langsung + Render Scale & FPS Override (Android 12+)
            Text(
                text = "Pilih Game Target (${targetPackages.size} dipilih)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (installedApps.isEmpty()) {
                Text(
                    text = "Belum ada daftar game terdeteksi. Tambahkan game di tab Fitur terlebih dahulu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        val selected = app.packageName in targetPackages
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleTargetPackage(app.packageName) },
                            label = {
                                Text(
                                    text = app.appName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
            Text(
                text = "Render Scale GPU & Batas FPS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("0.75", "0.85", "0.90", "disable").forEach { sc ->
                    FilterChip(
                        selected = selectedScale == sc,
                        onClick = { selectedScale = sc },
                        label = { Text(if (sc == "disable") "Normal" else "${sc}x", maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("60", "90", "120", "disable").forEach { fps ->
                    FilterChip(
                        selected = selectedFps == fps,
                        onClick = { selectedFps = fps },
                        label = { Text(if (fps == "disable") "Auto" else "${fps}FPS", maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            FilledTonalButton(
                onClick = {
                    if (targetPackages.isEmpty()) {
                        statusText = "Pilih minimal 1 game di kartu Target Game di bawah terlebih dahulu."
                        return@FilledTonalButton
                    }
                    execPro("Terapkan Scale ${selectedScale} & ${selectedFps} FPS") { _, targets ->
                        buildString {
                            targets.forEach { pkg ->
                                appendLine("cmd game set --mode 2 --downscale $selectedScale --fps $selectedFps $pkg 2>/dev/null || true")
                            }
                        }
                    }
                },
                enabled = !isRunning,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Terapkan Scale & FPS ke Game Terpilih", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // 3. Bekukan App Latar & Reset Normal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        execPro("Bekukan App Latar (Restricted)") { _, targets ->
                            buildString {
                                appendLine("for p in $(pm list packages -3 | cut -d: -f2); do")
                                appendLine("  case \"\$p\" in")
                                append("    ${context.packageName}|moe.shizuku.privileged.api")
                                targets.forEach { append("|$it") }
                                appendLine(") continue ;;")
                                appendLine("  esac")
                                appendLine("  am set-standby-bucket \"\$p\" restricted >/dev/null 2>&1 || true")
                                appendLine("done")
                            }
                        }
                    },
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bekukan Latar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        execPro("Reset Semua PRO Boost") { hasRoot, targets ->
                            buildString {
                                appendLine("cmd power set-fixed-performance-mode-enabled false 2>/dev/null || true")
                                appendLine("settings delete global activity_manager_constants >/dev/null 2>&1 || true")
                                appendLine("settings put global window_animation_scale 1.0 >/dev/null 2>&1 || true")
                                appendLine("settings put global transition_animation_scale 1.0 >/dev/null 2>&1 || true")
                                appendLine("settings put global animator_duration_scale 1.0 >/dev/null 2>&1 || true")
                                appendLine("settings put system pointer_speed 0 >/dev/null 2>&1 || true")
                                targets.forEach { pkg ->
                                    appendLine("cmd game set --mode 1 --downscale disable --fps disable $pkg >/dev/null 2>&1 || true")
                                }
                                appendLine("for p in $(pm list packages -3 | cut -d: -f2); do")
                                appendLine("  am set-standby-bucket \"\$p\" active >/dev/null 2>&1 || true")
                                appendLine("done")
                                if (hasRoot) {
                                    appendLine("for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do [ -w \"\$g\" ] && echo schedutil > \"\$g\" 2>/dev/null; done")
                                    appendLine("[ -w /sys/class/kgsl/kgsl-3d0/devfreq/governor ] && echo msm-adreno-tz > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true")
                                    appendLine("[ -w /proc/sys/vm/swappiness ] && echo 60 > /proc/sys/vm/swappiness 2>/dev/null || true")
                                    appendLine("for q in /sys/block/*/queue/read_ahead_kb; do [ -w \"\$q\" ] && echo 128 > \"\$q\" 2>/dev/null; done")
                                }
                            }
                        }
                    },
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset Normal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}