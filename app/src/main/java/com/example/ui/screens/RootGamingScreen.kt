package com.example.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gamespace.RootAccessManager
import com.example.tweak.RootGamingPreset
import com.example.tweak.RootGamingProfile
import com.example.tweak.RootGamingTweakManager
import com.example.ui.theme.PrimeBadge
import com.example.ui.theme.PrimeCard
import kotlinx.coroutines.launch

@Composable
fun RootFeatureMenuCard(
    profile: RootGamingProfile,
    isRootActive: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val statusText = when {
        !isRootActive -> "Root Belum Aktif"
        profile.enabled -> "Otomatis Aktif di GAME PRIME"
        else -> "Siap Digunakan (Mati)"
    }
    PrimeCard(
        modifier = Modifier.fillMaxWidth(),
        accent = cs.tertiary,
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
                    .background(cs.tertiary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = "Mode Root Gaming",
                    tint = cs.tertiary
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
                        text = "Mode Root Gaming",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    PrimeBadge("ROOT")
                }
                Text(
                    text = "Boost GPU Adreno/Mali, Uclamp, Bypass Charging • $statusText",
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
fun RootGamingScreen(
    profile: RootGamingProfile,
    onProfileChange: (RootGamingProfile) -> Unit,
    onBack: () -> Unit,
    onRestoreNow: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val isRootActive by RootAccessManager.isActivated.collectAsState()
    val isCheckingRoot by RootAccessManager.isChecking.collectAsState()
    val rootError by RootAccessManager.lastError.collectAsState()
    val isLegacyAndroid = Build.VERSION.SDK_INT < Build.VERSION_CODES.S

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
                    text = "Mode Root Gaming",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                Text(
                    text = "Otomatis aktif saat game dibuka lewat GAME PRIME",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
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
            // 1. Status Root
            val statusColor = if (isRootActive) cs.primary else cs.error
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isRootActive) "Akses Root Aktif (su)" else "Akses Root Belum Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor
                        )
                    }
                    Text(
                        text = if (isRootActive) {
                            "Perangkat siap menjalankan optimasi kernel, GPU, dan daya secara otomatis."
                        } else {
                            rootError ?: "Fitur di halaman ini khusus perangkat yang sudah di-root (Magisk / KernelSU)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface.copy(alpha = 0.85f)
                    )
                    if (!isRootActive) {
                        Button(
                            onClick = { scope.launch { RootAccessManager.activateRoot(context) } },
                            enabled = !isCheckingRoot,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary
                            )
                        ) {
                            Text(
                                text = if (isCheckingRoot) "Memeriksa izin su…" else "Aktifkan Root Sekarang",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Master Switch
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .alpha(if (isRootActive) 1f else 0.5f),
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
                            text = "Dipasang sebelum game mulai dan dikembalikan normal saat GAME PRIME ditutup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.enabled,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = cs.primary,
                            checkedThumbColor = cs.onPrimary
                        )
                    )
                }
            }

            // 3. Preset Cepat
            PrimeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isRootActive) 1f else 0.5f),
                accent = cs.secondary
            ) {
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
                        RootGamingPreset.entries.forEach { preset ->
                            val selected = when (preset) {
                                RootGamingPreset.AMAN -> !profile.gpuBoost && profile.cpuUclampBoost && profile.processPriority && !profile.bypassCharging && !profile.smartThermal && !profile.touchGameMode
                                RootGamingPreset.PUSH_RANK -> profile.gpuBoost && profile.cpuUclampBoost && profile.processPriority && profile.bypassCharging && !profile.smartThermal && profile.touchGameMode
                                RootGamingPreset.MAKSIMAL -> profile.gpuBoost && profile.cpuUclampBoost && profile.processPriority && profile.bypassCharging && profile.smartThermal && profile.touchGameMode
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) cs.primary else cs.surfaceContainerHighest)
                                    .clickable(enabled = isRootActive) {
                                        onProfileChange(
                                            RootGamingTweakManager.applyPreset(
                                                profile.copy(enabled = true),
                                                preset
                                            )
                                        )
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        text = "Pilih preset di atas untuk langsung mengatur semua opsi, atau atur manual di bawah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // 4. Kategori: Grafik & Tekstur Root
            PrimeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isRootActive) 1f else 0.5f),
                accent = cs.primary
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "GRAFIK & TEKSTUR ROOT",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    RootSwitchRow(
                        title = "Force resetprop (Tekstur)",
                        desc = "Memakai resetprop Magisk/KernelSU agar setelan tekstur lebih tembus di ROM ketat.",
                        checked = profile.useResetprop,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(useResetprop = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    Text(
                        text = if (isLegacyAndroid) {
                            "Downscale Resolusi (Android 10/11)"
                        } else {
                            "Downscale Resolusi Alternatif (wm size)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Menurunkan resolusi layar sementara selama game berjalan (otomatis kembali saat keluar).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1.0f to "Asli", 0.85f to "85%", 0.75f to "75%", 0.60f to "60%").forEach { (scale, label) ->
                            val selected = kotlin.math.abs(profile.legacyDownscaleScale - scale) < 0.02f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) cs.primary else cs.surfaceContainerHighest)
                                    .clickable(enabled = isRootActive) {
                                        onProfileChange(profile.copy(legacyDownscaleScale = scale))
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 5. Kategori: Stabilitas FPS & Kernel
            PrimeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isRootActive) 1f else 0.5f),
                accent = cs.secondary
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "STABILITAS FPS & KERNEL",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    RootSwitchRow(
                        title = "Boost GPU (Adreno & Mali)",
                        desc = "Menjaga frekuensi GPU tetap responsif agar FPS tidak drop saat war.",
                        checked = profile.gpuBoost,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(gpuBoost = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    RootSwitchRow(
                        title = "Prioritas Core CPU (Uclamp)",
                        desc = "Mengarahkan proses game ke core kencang tanpa mengunci semua core terus-menerus.",
                        checked = profile.cpuUclampBoost,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(cpuUclampBoost = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    RootSwitchRow(
                        title = "Prioritas Proses & Anti-Kill",
                        desc = "Menaikkan prioritas CPU/I/O game dan mencegah game tertutup paksa saat RAM penuh.",
                        checked = profile.processPriority,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(processPriority = it)) }
                    )
                }
            }

            // 6. Kategori: Suhu, Daya & Sentuhan
            PrimeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isRootActive) 1f else 0.5f),
                accent = cs.tertiary
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "SUHU, DAYA & SENTUHAN",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    RootSwitchRow(
                        title = "Bypass Charging saat Main",
                        desc = "Menahan pengisian baterai saat main sambil cas agar HP lebih dingin (hanya jika kernel mendukung).",
                        checked = profile.bypassCharging,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(bypassCharging = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    RootSwitchRow(
                        title = "Smart Thermal (Auto-aman 44.5°C)",
                        desc = "Menunda penurunan FPS akibat panas, otomatis kembali ke mode aman jika suhu ≥ 44.5°C.",
                        checked = profile.smartThermal,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(smartThermal = it)) }
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                    RootSwitchRow(
                        title = "Mode Sentuh Kernel",
                        desc = "Mengaktifkan touch game mode langsung di driver layar sentuh (pada kernel yang mendukung).",
                        checked = profile.touchGameMode,
                        enabled = isRootActive,
                        onCheckedChange = { onProfileChange(profile.copy(touchGameMode = it)) }
                    )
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
                    Text("1. Pastikan Akses Root aktif di bagian atas.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("2. Nyalakan switch otomatis & pilih preset (misal Push Rank).", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("3. Buka game lewat Launch GAME PRIME — semua setelan aktif otomatis dan pulih saat game ditutup.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Bar Bawah: Pulihkan Manual (jaga-jaga)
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
                        onRestoreNow(
                            RootGamingTweakManager.buildRestoreScript(
                                profile.copy(
                                    legacyDownscaleScale = 0.85f,
                                    gpuBoost = true,
                                    cpuUclampBoost = true,
                                    bypassCharging = true,
                                    smartThermal = true,
                                    touchGameMode = true
                                )
                            )
                        )
                    },
                    enabled = isRootActive,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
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
private fun RootSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    enabled: Boolean,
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
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cs.primary,
                checkedThumbColor = cs.onPrimary
            )
        )
    }
}
