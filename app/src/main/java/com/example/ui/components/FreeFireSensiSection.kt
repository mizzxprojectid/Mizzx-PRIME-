package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ffsensi.model.FreeFireApp
import com.example.ffsensi.model.FreeFirePackages
import com.example.ffsensi.model.SensiProfilePreset
import com.example.ffsensi.model.SensitivityRecommendation
import com.example.ffsensi.ui.SensiCalibratorDialog
import com.example.optimizer.model.TweakRisk
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeBadge
import com.example.ui.theme.PrimeCard
import kotlin.math.roundToInt

/**
 * Kartu & dialog Free Fire Sensi & Kalibrator Sentuh yang menghubungkan
 * FreeFireSensiEngine, FreeFireDetector, dan SensiCalibratorDialog ke layar Feature.
 */
@Composable
fun FreeFireSensiSection(
    isShellConnected: Boolean,
    installedGames: List<FreeFireApp>,
    selectedPreset: SensiProfilePreset,
    targetPackage: String,
    isExecuting: Boolean,
    progressText: String?,
    latestRecommendation: SensitivityRecommendation?,
    onRefreshGames: () -> Unit,
    onSelectPreset: (SensiProfilePreset) -> Unit,
    onSelectTargetPackage: (String) -> Unit,
    onSaveRecommendation: (SensitivityRecommendation) -> Unit,
    onApplyProfile: () -> Unit,
    onRestoreProfile: () -> Unit,
    onCleanCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    var showCalibrator by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    PrimeCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ff_sensi_card"),
        accent = cs.primary,
        onClick = { showDialog = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "FF Sensi & Kalibrator",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        PrimeBadge(selectedPreset.label)
                    }
                    val targetLabel = if (targetPackage == FreeFirePackages.FREE_FIRE_MAX) "FF MAX" else "FF Ori"
                    val recText = latestRecommendation?.let { " • Gen ${it.generalSensi} / ${it.dpiRecommendation}dpi" } ?: ""
                    Text(
                        text = "$targetLabel$recText • ${if (isShellConnected) "Siap" else "Kalibrator Offline"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Buka FF Sensi & Kalibrator",
                tint = cs.onSurfaceVariant
            )
        }
    }

    if (showDialog) {
        LaunchedEffect(Unit) { onRefreshGames() }
        Dialog(
            onDismissRequest = { if (!isExecuting) showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .clickable { if (!isExecuting) showDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surface,
                    tonalElevation = 8.dp,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Free Fire Sensi & Kalibrator",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tuning sentuhan, Game Mode, dan uji latensi sentuh",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { if (!isExecuting) showDialog = false },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Target package selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Target Game",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant
                            )
                            val ffInstalled = installedGames.firstOrNull { it.packageName == FreeFirePackages.FREE_FIRE }?.isInstalled == true
                            val ffMaxInstalled = installedGames.firstOrNull { it.packageName == FreeFirePackages.FREE_FIRE_MAX }?.isInstalled == true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = targetPackage == FreeFirePackages.FREE_FIRE,
                                    onClick = { onSelectTargetPackage(FreeFirePackages.FREE_FIRE) },
                                    label = {
                                        Text(
                                            if (ffInstalled) "Free Fire (Terpasang)" else "Free Fire",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("ff_target_ori")
                                )
                                FilterChip(
                                    selected = targetPackage == FreeFirePackages.FREE_FIRE_MAX,
                                    onClick = { onSelectTargetPackage(FreeFirePackages.FREE_FIRE_MAX) },
                                    label = {
                                        Text(
                                            if (ffMaxInstalled) "FF MAX (Terpasang)" else "FF MAX",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("ff_target_max")
                                )
                            }
                        }

                        // Preset selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Preset Optimasi Sentuh",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant
                            )
                            SensiProfilePreset.entries.forEach { preset ->
                                val selected = preset == selectedPreset
                                val riskColor = when (preset.risk) {
                                    TweakRisk.LOW -> cs.secondary
                                    TweakRisk.MEDIUM -> cs.tertiary
                                    TweakRisk.HIGH -> cs.primary
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) cs.primary else cs.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isExecuting) { onSelectPreset(preset) }
                                        .testTag("ff_preset_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) cs.primary else cs.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = riskColor.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = preset.risk.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = riskColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = preset.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Latest saved calibration card
                        latestRecommendation?.let { rec ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Hasil Kalibrasi Terakhir (${rec.measuredTouchLatencyMs.roundToInt()}ms • ${rec.touchPrecisionPercent.roundToInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary
                                    )
                                    Text(
                                        text = "Gen ${rec.generalSensi} • RedDot ${rec.redDotSensi} • 2x ${rec.scope2xSensi} • 4x ${rec.scope4xSensi} • AWM ${rec.awmSensi} • FreeLook ${rec.freeLookSensi} • DPI ${rec.dpiRecommendation}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = cs.onSurface
                                    )
                                }
                            }
                        }

                        // Calibrator trigger (works offline!)
                        OutlinedButton(
                            onClick = { showCalibrator = true },
                            enabled = !isExecuting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_ff_calibrator_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buka Kalibrator Sentuh (Offline)")
                        }

                        if (isExecuting && progressText != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = progressText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.primary
                                )
                            }
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestoreProfile,
                                enabled = isShellConnected && !isExecuting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ff_restore_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pulihkan", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onCleanCache,
                                enabled = isShellConnected && !isExecuting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ff_clean_cache_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Trim Cache", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }

                        Button(
                            onClick = onApplyProfile,
                            enabled = isShellConnected && !isExecuting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ff_apply_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isExecuting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Menerapkan...")
                            } else {
                                Text(
                                    text = if (isShellConnected) "Terapkan Profil & Buka Game" else "Butuh Shizuku / ADB Nirkabel",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCalibrator) {
        SensiCalibratorDialog(
            onDismiss = { showCalibrator = false },
            onSaveRecommendation = { rec ->
                onSaveRecommendation(rec)
                showCalibrator = false
            }
        )
    }
}
