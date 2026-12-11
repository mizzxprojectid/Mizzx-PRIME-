package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tweak.NonRootGamingProfile
import com.example.tweak.NonRootGamingTweakManager
import com.example.tweak.NonRootPreset
import com.example.tweak.TextureTarget
import com.example.ui.theme.PrimeBadge
import com.example.ui.theme.PrimeCard

@Composable
fun NonRootFeatureMenuCard(
    profile: NonRootGamingProfile,
    isBridgeReady: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val statusText = when {
        !isBridgeReady -> "Shell Offline"
        profile.enabled -> "Otomatis Aktif di GAME PRIME"
        else -> "Siap Digunakan"
    }
    PrimeCard(
        modifier = Modifier.fillMaxWidth(),
        accent = cs.secondary,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.secondary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Optimasi Non-Root",
                    tint = cs.secondary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Optimasi Non-Root",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    PrimeBadge("SHIZUKU")
                }
                Text(
                    text = "Anti-ping spike, hibernasi app berat, & optimasi 1-tap • $statusText",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
fun NonRootGamingScreen(
    profile: NonRootGamingProfile,
    targetGameName: String,
    targetPackageName: String,
    availableApps: List<TextureTarget>,
    isBridgeReady: Boolean,
    isExecuting: Boolean,
    onProfileChange: (NonRootGamingProfile) -> Unit,
    onRunShellScript: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    var showAppPicker by remember { mutableStateOf(false) }
    var appQuery by remember { mutableStateOf("") }

    val diagnostics = remember(context) { readDeviceDiagnostics(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surfaceContainerHigh)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = cs.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Optimasi Non-Root",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                Text(
                    text = "Terhubung ke GAME PRIME • Target: $targetGameName",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Banner Status Koneksi Shizuku / ADB
            if (!isBridgeReady) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = cs.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, cs.error.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Shizuku / Wireless ADB Belum Tersambung",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.error
                        )
                        Text(
                            text = "Hubungkan Shizuku atau Wireless ADB di menu utama agar optimasi non-root bisa dijalankan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // 2. Kartu Diagnostik & Optimasi Cepat 1-Tap
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CEK KONDISI & OPTIMASI CEPAT",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiagnosticChip(
                            modifier = Modifier.weight(1f),
                            label = "RAM Bebas",
                            value = diagnostics.freeRamText
                        )
                        DiagnosticChip(
                            modifier = Modifier.weight(1f),
                            label = "Suhu Baterai",
                            value = diagnostics.tempText
                        )
                        DiagnosticChip(
                            modifier = Modifier.weight(1f),
                            label = "Hemat Daya",
                            value = if (diagnostics.powerSaveOn) "Aktif" else "Mati"
                        )
                    }
                    Button(
                        onClick = {
                            onRunShellScript(
                                NonRootGamingTweakManager.buildQuickOptimizeScript(
                                    profile = profile,
                                    gamePackage = targetPackageName
                                )
                            )
                        },
                        enabled = isBridgeReady && !isExecuting,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (isExecuting) "Sedang mengoptimalkan…" else "Optimasi Cepat Sekarang",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // 3. Master Switch Otomatis GAME PRIME
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.secondary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aktifkan otomatis di GAME PRIME",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Dipasang sebelum game dibuka lewat GAME PRIME dan dikembalikan normal saat keluar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.enabled,
                        onCheckedChange = { onProfileChange(profile.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = cs.primary,
                            checkedThumbColor = cs.onPrimary
                        )
                    )
                }
            }

            // 4. Preset Cepat
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PRESET CEPAT",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NonRootPreset.entries.forEach { preset ->
                            val selected = when (preset) {
                                NonRootPreset.SEIMBANG -> profile.wifiLowLatency && profile.disablePowerSaver && !profile.hibernateApps
                                NonRootPreset.ANTI_LAG -> profile.wifiLowLatency && profile.disablePowerSaver && profile.hibernateApps
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) cs.primary else cs.surfaceContainerHighest)
                                    .clickable {
                                        onProfileChange(
                                            NonRootGamingTweakManager.applyPreset(
                                                profile.copy(enabled = true),
                                                preset
                                            )
                                        )
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 5. Opsi Optimasi Non-Root
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.secondary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PENGATURAN OPTIMASI",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    NonRootSwitchRow(
                        title = "Anti-Ping Spike & Jaringan Game",
                        desc = "Aktifkan Wi-Fi low-latency, kurangi scan Wi-Fi, dan kecualikan game dari Doze.",
                        checked = profile.wifiLowLatency,
                        onCheckedChange = { onProfileChange(profile.copy(wifiLowLatency = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    NonRootSwitchRow(
                        title = "Matikan Penghemat Baterai Saat Main",
                        desc = "Menonaktifkan Battery Saver sementara supaya performa CPU/GPU tidak dibatasi.",
                        checked = profile.disablePowerSaver,
                        onCheckedChange = { onProfileChange(profile.copy(disablePowerSaver = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    NonRootSwitchRow(
                        title = "Kompilasi Cepat Game (speed-profile)",
                        desc = "Ikut mengompilasi bytecode game saat tombol Optimasi Cepat ditekan agar loading lebih mulus.",
                        checked = profile.speedProfileCompile,
                        onCheckedChange = { onProfileChange(profile.copy(speedProfileCompile = it)) }
                    )
                }
            }

            // 6. Auto-Hibernasi Aplikasi Berat
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.tertiary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NonRootSwitchRow(
                        title = "Auto-Hibernasi Aplikasi Berat",
                        desc = "Menahan aplikasi pilihan di latar belakang selama sesi GAME PRIME, lalu pulihkan saat keluar.",
                        checked = profile.hibernateApps,
                        onCheckedChange = { onProfileChange(profile.copy(hibernateApps = it)) }
                    )
                    Text(
                        text = if (profile.hibernatedPackages.isEmpty()) {
                            "Belum ada aplikasi dipilih."
                        } else {
                            "${profile.hibernatedPackages.size} aplikasi akan dihibernasi saat main."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    TextButton(onClick = { showAppPicker = !showAppPicker }) {
                        Text(
                            text = if (showAppPicker) "Tutup daftar aplikasi" else "Pilih aplikasi berat…",
                            fontSize = 12.sp
                        )
                    }
                    if (showAppPicker) {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            singleLine = true,
                            label = { Text("Cari nama atau package") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val query = appQuery.trim()
                        val filtered = remember(availableApps, query, targetPackageName) {
                            availableApps
                                .filter { !it.isKnownGame && it.packageName != targetPackageName }
                                .filter {
                                    query.isEmpty() ||
                                        it.appName.contains(query, ignoreCase = true) ||
                                        it.packageName.contains(query, ignoreCase = true)
                                }
                                .sortedBy { it.appName.lowercase() }
                        }
                        filtered.take(20).forEach { app ->
                            val checked = app.packageName in profile.hibernatedPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val next = if (checked) {
                                            profile.hibernatedPackages - app.packageName
                                        } else {
                                            profile.hibernatedPackages + app.packageName
                                        }
                                        onProfileChange(profile.copy(hibernatedPackages = next))
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                text = "Tidak ada aplikasi yang cocok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 7. Cara Pakai Singkat
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "CARA PAKAI",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    Text("1. Pastikan Shizuku atau Wireless ADB sudah tersambung.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("2. Tekan Optimasi Cepat sebelum main atau nyalakan mode otomatis.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("3. Buka game lewat Launch GAME PRIME — semua otomatis pulih saat game ditutup.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Bar Bawah: Pulihkan Manual
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onProfileChange(profile.copy(enabled = false))
                        val restore = NonRootGamingTweakManager.buildRestoreScript(
                            profile = profile.copy(
                                wifiLowLatency = true,
                                disablePowerSaver = true,
                                hibernateApps = profile.hibernatedPackages.isNotEmpty()
                            ),
                            gamePackage = targetPackageName
                        )
                        if (restore.isNotBlank()) onRunShellScript(restore)
                    },
                    enabled = isBridgeReady && !isExecuting,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .alpha(if (isBridgeReady) 1f else 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Text("Pulihkan Semua ke Normal", color = cs.onSurface, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = cs.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NonRootSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cs.primary,
                checkedThumbColor = cs.onPrimary
            )
        )
    }
}

private data class DeviceDiagnostics(
    val freeRamText: String,
    val tempText: String,
    val powerSaveOn: Boolean
)

private fun readDeviceDiagnostics(context: Context): DeviceDiagnostics {
    val am = context.getSystemService(ActivityManager::class.java)
    val mi = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(mi)
    val availGb = mi.availMem / 1_073_741_824.0
    val freeRamText = if (availGb > 0) String.format("%.1f GB", availGb) else "--"

    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
    val tempText = if (tempTenths > 0) String.format("%.1f°C", tempTenths / 10f) else "--"

    val pm = context.getSystemService(PowerManager::class.java)
    val powerSaveOn = pm?.isPowerSaveMode == true

    return DeviceDiagnostics(freeRamText, tempText, powerSaveOn)
}
