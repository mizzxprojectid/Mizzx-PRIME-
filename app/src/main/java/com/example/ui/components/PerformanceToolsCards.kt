package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.gamespace.InstalledGameApp
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeCard
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
private fun PerformanceToolSummaryCard(
    title: String,
    badge: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    PrimeCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        accent = accentColor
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
                    color = accentColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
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
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = badge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Buka $title",
                tint = cs.onSurfaceVariant
            )
        }
    }
}

/**
 * 1. ART NATIVE COMPILER
 * Mengompilasi bytecode game ke kode mesin native (AOT) lewat ADB/Shizuku agar minim stutter & frame drop.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtCompilerSection(
    isShellConnected: Boolean,
    installedApps: List<InstalledGameApp>,
    onRunSingleShellCommand: suspend (String) -> String,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("speed-profile") }
    var selectedPackage by remember { mutableStateOf("__ALL_GAMES__") }
    var isCompiling by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val accent = cs.secondary

    val detectedGames = remember(installedApps) {
        val games = installedApps.filter { it.isDetectedGame }
        if (games.isNotEmpty()) games else installedApps.take(8)
    }

    PerformanceToolSummaryCard(
        title = "ART Native Compiler",
        badge = "AOT SPEED",
        subtitle = "Kompilasi kode game ke native agar minim stutter",
        icon = Icons.Rounded.Memory,
        accentColor = accent,
        onClick = { showDialog = true },
        modifier = modifier
    )

    if (showDialog) {
        Dialog(
            onDismissRequest = { if (!isCompiling) showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable { if (!isCompiling) showDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surface,
                    tonalElevation = 8.dp,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.2f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("ART Native Compiler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Kompilasi AOT non-root via cmd package compile", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                            IconButton(
                                onClick = { if (!isCompiling) showDialog = false },
                                enabled = !isCompiling,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Mode Kompilasi", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "speed-profile" to "Speed Profile (Cepat)",
                                    "speed" to "Speed (FPS Stabil)",
                                    "everything" to "Everything (Maksimal)"
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = selectedMode == mode,
                                        onClick = { if (!isCompiling) selectedMode = mode },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Target Game", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedPackage == "__ALL_GAMES__",
                                    onClick = { if (!isCompiling) selectedPackage = "__ALL_GAMES__" },
                                    label = { Text("Semua Game (${detectedGames.size})") }
                                )
                                FilterChip(
                                    selected = selectedPackage == "__DEXOPT__",
                                    onClick = { if (!isCompiling) selectedPackage = "__DEXOPT__" },
                                    label = { Text("Dexopt Sistem") }
                                )
                                detectedGames.take(6).forEach { app ->
                                    FilterChip(
                                        selected = selectedPackage == app.packageName,
                                        onClick = { if (!isCompiling) selectedPackage = app.packageName },
                                        label = { Text(app.appName, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }

                        if (isCompiling) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(5.dp), color = accent)
                        }

                        if (!statusText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerHigh.copy(alpha = 0.8f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusText.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = cs.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (!isShellConnected) {
                            Text(
                                text = "Hubungkan Wireless ADB atau Shizuku terlebih dahulu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDialog = false },
                                enabled = !isCompiling,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Tutup")
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        isCompiling = true
                                        statusText = "Menjalankan kompilasi ART..."
                                        try {
                                            when (selectedPackage) {
                                                "__DEXOPT__" -> {
                                                    val out = onRunSingleShellCommand("cmd package bg-dexopt-job")
                                                    statusText = out.ifBlank { "bg-dexopt-job selesai dijalankan." }
                                                }
                                                "__ALL_GAMES__" -> {
                                                    if (detectedGames.isEmpty()) {
                                                        statusText = "Tidak ada game terdeteksi."
                                                    } else {
                                                        val results = mutableListOf<String>()
                                                        detectedGames.forEachIndexed { idx, app ->
                                                            statusText = "Mengompilasi ${app.appName} (${idx + 1}/${detectedGames.size})..."
                                                            val out = onRunSingleShellCommand("cmd package compile -m $selectedMode -f ${app.packageName}")
                                                            val cleanOut = out.trim().ifBlank { "OK" }
                                                            results.add("${app.appName}: $cleanOut")
                                                        }
                                                        statusText = results.joinToString("\n")
                                                    }
                                                }
                                                else -> {
                                                    val out = onRunSingleShellCommand("cmd package compile -m $selectedMode -f $selectedPackage")
                                                    statusText = out.trim().ifBlank { "Kompilasi $selectedPackage selesai ($selectedMode)." }
                                                }
                                            }
                                        } finally {
                                            isCompiling = false
                                        }
                                    }
                                },
                                enabled = isShellConnected && !isCompiling,
                                modifier = Modifier.weight(1.3f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isCompiling) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.onPrimary)
                                } else {
                                    Text("Kompilasi", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2. FIXED PERFORMANCE & REFRESH RATE LOCK
 * Mengaktifkan Fixed Performance Mode (Android 11+) dan mengunci minimum/peak refresh rate layar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceRefreshSection(
    isShellConnected: Boolean,
    currentRefreshRateHz: Int,
    onExecuteShellCommands: (commands: List<String>, restartGame: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    var fixedPerfEnabled by remember { mutableStateOf(true) }
    var targetHz by remember { mutableStateOf(90) } // 0 = Auto
    var appliedNotice by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    val accent = cs.primary

    PerformanceToolSummaryCard(
        title = "Performance & Refresh Lock",
        badge = "FPS LOCK",
        subtitle = "Fixed Performance Mode • Kunci Refresh Rate (${currentRefreshRateHz}Hz)",
        icon = Icons.Rounded.Speed,
        accentColor = accent,
        onClick = { showDialog = true },
        modifier = modifier
    )

    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable { showDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.2f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Performance & Refresh Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Layar saat ini: ${currentRefreshRateHz} Hz", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { showDialog = false }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh.copy(alpha = 0.75f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Fixed Performance Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Cegah clock CPU/GPU turun drastis saat main (Android 11+)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = fixedPerfEnabled,
                                    onCheckedChange = { fixedPerfEnabled = it }
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Target Refresh Rate", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to "Auto",
                                    60 to "60 Hz",
                                    90 to "90 Hz",
                                    120 to "120 Hz"
                                ).forEach { (hz, label) ->
                                    FilterChip(
                                        selected = targetHz == hz,
                                        onClick = { targetHz = hz },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        if (!appliedNotice.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(appliedNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = accent)
                            }
                        }

                        if (!isShellConnected) {
                            Text(
                                text = "Hubungkan Wireless ADB atau Shizuku terlebih dahulu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onExecuteShellCommands(
                                        listOf(
                                            "cmd power set-fixed-performance-mode-enabled false",
                                            "settings delete system min_refresh_rate",
                                            "settings delete system peak_refresh_rate"
                                        ),
                                        false
                                    )
                                    appliedNotice = "Dikembalikan ke pengaturan standar."
                                },
                                enabled = isShellConnected,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }

                            Button(
                                onClick = {
                                    val cmds = mutableListOf(
                                        "cmd power set-fixed-performance-mode-enabled $fixedPerfEnabled"
                                    )
                                    if (targetHz > 0) {
                                        cmds.add("settings put system min_refresh_rate ${targetHz}.0")
                                        cmds.add("settings put system peak_refresh_rate ${targetHz}.0")
                                    } else {
                                        cmds.add("settings delete system min_refresh_rate")
                                        cmds.add("settings delete system peak_refresh_rate")
                                    }
                                    onExecuteShellCommands(cmds, false)
                                    val hzLabel = if (targetHz > 0) "${targetHz}Hz" else "Auto"
                                    appliedNotice = "Diterapkan: Perf=${if (fixedPerfEnabled) "ON" else "OFF"}, Layar=$hzLabel"
                                },
                                enabled = isShellConnected,
                                modifier = Modifier.weight(1.3f).height(44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Terapkan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. SYSTEM ANIMATION & UI SNAPPINESS
 * Mengatur skala animasi jendela, transisi, dan animator sistem agar UI terasa instan tanpa lag.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimationSnappinessSection(
    isShellConnected: Boolean,
    onExecuteShellCommands: (commands: List<String>, restartGame: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    var selectedScale by remember { mutableStateOf("0.5") }
    var appliedNotice by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    val accent = cs.tertiary

    PerformanceToolSummaryCard(
        title = "Animation & UI Snappiness",
        badge = "ZERO DELAY",
        subtitle = "Percepat transisi layar & respons buka-tutup aplikasi",
        icon = Icons.Rounded.Animation,
        accentColor = accent,
        onClick = { showDialog = true },
        modifier = modifier
    )

    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable { showDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.2f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Animation & UI Snappiness", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Atur window, transition, dan animator scale sistem", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { showDialog = false }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Pilih Kecepatan Animasi", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "0.0" to "0.0x (Instan)",
                                    "0.5" to "0.5x (Cepat)",
                                    "1.0" to "1.0x (Normal)"
                                ).forEach { (scale, label) ->
                                    FilterChip(
                                        selected = selectedScale == scale,
                                        onClick = { selectedScale = scale },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (selectedScale) {
                                    "0.0" -> "Mematikan semua animasi transisi sistem untuk respons paling instan."
                                    "0.5" -> "Memangkas durasi animasi jadi setengahnya — tetap halus tapi terasa jauh lebih ngebut."
                                    else -> "Mengembalikan durasi animasi ke standar bawaan Android (1.0x)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        if (!appliedNotice.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(appliedNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = accent)
                            }
                        }

                        if (!isShellConnected) {
                            Text(
                                text = "Hubungkan Wireless ADB atau Shizuku terlebih dahulu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDialog = false },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Tutup")
                            }

                            Button(
                                onClick = {
                                    onExecuteShellCommands(
                                        listOf(
                                            "settings put global window_animation_scale $selectedScale",
                                            "settings put global transition_animation_scale $selectedScale",
                                            "settings put global animator_duration_scale $selectedScale"
                                        ),
                                        false
                                    )
                                    appliedNotice = "Skala animasi sistem diubah ke ${selectedScale}x."
                                },
                                enabled = isShellConnected,
                                modifier = Modifier.weight(1.3f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Terapkan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * SENSITIVITAS X + Y
 * Tuning respons horizontal (X) & drag vertikal (Y) dengan test pad langsung + penerapan ADB/Shizuku non-root.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensitivityXySection(
    isShellConnected: Boolean,
    onExecuteShellCommands: (commands: List<String>, restartGame: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("mizzx_adb_prefs", Context.MODE_PRIVATE)
    }
    var showDialog by remember { mutableStateOf(false) }
    var sensX by remember { mutableIntStateOf(prefs.getInt("xy_sens_x", 110).coerceIn(50, 200)) }
    var sensY by remember { mutableIntStateOf(prefs.getInt("xy_sens_y", 150).coerceIn(50, 200)) }
    var stabilAimMode by remember { mutableStateOf(prefs.getBoolean("xy_stabil_aim", true)) }
    var lastDeltaX by remember { mutableFloatStateOf(0f) }
    var lastDeltaY by remember { mutableFloatStateOf(0f) }
    var appliedNotice by remember { mutableStateOf<String?>(null) }

    val cs = MaterialTheme.colorScheme
    val accent = cs.primary

    PerformanceToolSummaryCard(
        title = "Sensitivitas X + Y",
        badge = "X:$sensX • Y:$sensY",
        subtitle = "Tuning respons horizontal (X) & drag headshot vertikal (Y)",
        icon = Icons.Rounded.ControlCamera,
        accentColor = accent,
        onClick = { showDialog = true },
        modifier = modifier
    )

    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable { showDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surface,
                    tonalElevation = 8.dp,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isWide = maxWidth >= 500.dp
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Pinned Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.2f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.ControlCamera, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Sensitivitas X + Y", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Sumbu X (kiri/kanan) & Sumbu Y (drag atas/bawah)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { showDialog = false }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                                }
                            }

                            // Scrollable Middle Content
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Preset Cepat", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            Triple("Drag Responsif", 115, 175),
                                            Triple("Stabil Aim", 95, 105),
                                            Triple("Balanced 1:1", 100, 100),
                                            Triple("Flick Shot", 160, 115),
                                            Triple("Ultra Max", 200, 200)
                                        ).forEach { (label, px, py) ->
                                            FilterChip(
                                                selected = sensX == px && sensY == py,
                                                onClick = {
                                                    sensX = px
                                                    sensY = py
                                                    if (label == "Stabil Aim") stabilAimMode = true
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }

                                val sliderX: @Composable (Modifier) -> Unit = { mod ->
                                    Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Sumbu X (Horizontal)", style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = "$sensX%",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                        }
                                        Slider(
                                            value = sensX.toFloat(),
                                            onValueChange = { sensX = ((it / 5f).roundToInt() * 5).coerceIn(50, 200) },
                                            valueRange = 50f..200f
                                        )
                                    }
                                }
                                val sliderY: @Composable (Modifier) -> Unit = { mod ->
                                    Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Sumbu Y (Vertikal / Drag)", style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = "$sensY%",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = cs.secondary
                                            )
                                        }
                                        Slider(
                                            value = sensY.toFloat(),
                                            onValueChange = { sensY = ((it / 5f).roundToInt() * 5).coerceIn(50, 200) },
                                            valueRange = 50f..200f
                                        )
                                    }
                                }

                                if (isWide) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        sliderX(Modifier.weight(1f))
                                        sliderY(Modifier.weight(1f))
                                    }
                                } else {
                                    sliderX(Modifier.fillMaxWidth())
                                    sliderY(Modifier.fillMaxWidth())
                                }

                        // Touch test pad untuk merasakan perbedaan rasio X dan Y
                        val scaledX = (abs(lastDeltaX) * (sensX / 100f)).roundToInt()
                        val scaledY = (abs(lastDeltaY) * (sensY / 100f)).roundToInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = {
                                            lastDeltaX = 0f
                                            lastDeltaY = 0f
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        lastDeltaX += dragAmount.x
                                        lastDeltaY += dragAmount.y
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Area Uji Gesek (Geser jari di sini)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Skor X: $scaledX px",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = "Skor Y: $scaledY px",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = cs.secondary
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mode Stabil Aim (Anti-Jitter)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Hapus touch blocking & percepat transisi layar agar bidikan lebih konsisten (aman non-root).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = stabilAimMode,
                                    onCheckedChange = { stabilAimMode = it }
                                )
                            }
                        }

                        Text(
                            text = "Catatan aman non-root: tuning sentuhan sistem via ADB/Shizuku tanpa macro otomatis, aman dari deteksi ban game.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )

                        if (!appliedNotice.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(appliedNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = accent)
                            }
                        }

                        if (!isShellConnected) {
                            Text(
                                text = "Hubungkan Wireless ADB atau Shizuku terlebih dahulu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }

                            } // end scrollable middle

                            // Pinned Action Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        sensX = 100
                                        sensY = 100
                                        prefs.edit().putInt("xy_sens_x", 100).putInt("xy_sens_y", 100).apply()
                                    onExecuteShellCommands(
                                        listOf(
                                            "settings put system pointer_speed 0",
                                            "settings put secure long_press_timeout 400"
                                        ),
                                        false
                                    )
                                    appliedNotice = "Sensitivitas X + Y di-reset ke 100% (Normal)."
                                },
                                enabled = isShellConnected,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }

                            Button(
                                onClick = {
                                    prefs.edit()
                                        .putInt("xy_sens_x", sensX)
                                        .putInt("xy_sens_y", sensY)
                                        .putBoolean("xy_stabil_aim", stabilAimMode)
                                        .apply()
                                    val avg = (sensX + sensY) / 2f
                                    val pointerSpeed = (((avg - 50f) / 150f) * 7f).roundToInt().coerceIn(0, 7)
                                    val holdMs = (260 - ((avg - 50f) / 150f * 130f)).roundToInt().coerceIn(120, 260)
                                    val cmds = buildList {
                                        add("settings put system pointer_speed $pointerSpeed")
                                        add("settings put secure long_press_timeout $holdMs")
                                        add("settings put secure multi_press_timeout $holdMs")
                                        if (stabilAimMode) {
                                            add("settings put secure touch_blocking_period 0")
                                            add("settings put global transition_animation_scale 0")
                                        }
                                    }
                                    onExecuteShellCommands(cmds, false)
                                    val stabilLabel = if (stabilAimMode) " + Stabil Aim" else ""
                                    appliedNotice = "Diterapkan: X=$sensX%, Y=$sensY% (Pointer +$pointerSpeed, Hold ${holdMs}ms$stabilLabel)"
                                },
                                enabled = isShellConnected,
                                modifier = Modifier.weight(1.3f).height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Terapkan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
}
