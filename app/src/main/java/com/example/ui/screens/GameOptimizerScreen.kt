package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BenchmarkResultEntity
import com.example.data.OptimizerBackupEntity
import com.example.data.OptimizerLogEntity
import com.example.gamespace.GameHardwareTelemetry
import com.example.gamespace.InstalledGameApp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.optimizer.BenchmarkGrade
import com.example.optimizer.PrimeHardwareInfo
import com.example.optimizer.PrimeStressTestResult
import com.example.optimizer.StressSample
import com.example.optimizer.PrimeBenchmarkDetail
import com.example.optimizer.PrimeBenchmarkLiveState
import com.example.optimizer.PrimeBenchmarkStore
import com.example.optimizer.engine.GameOptimizerEngine
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.optimizer.model.OptimizationRunSummary
import com.example.optimizer.model.OptimizerModule
import com.example.optimizer.model.OptimizerPreset
import com.example.optimizer.model.TweakExecutionResult
import com.example.optimizer.model.TweakItem
import com.example.optimizer.model.TweakRisk
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameOptimizerScreen(
    isBridgeReady: Boolean,
    privilegeLabel: String,
    telemetry: GameHardwareTelemetry,
    installedGames: List<InstalledGameApp>,
    selectedPreset: OptimizerPreset,
    selectedModules: Set<OptimizerModule>,
    targetPackages: Set<String>,
    previewTweaks: List<Pair<TweakItem, String?>>,
    isExecuting: Boolean,
    progressEvent: GameOptimizerEngine.EngineProgressEvent?,
    runSummary: OptimizationRunSummary?,
    backups: List<OptimizerBackupEntity>,
    logs: List<OptimizerLogEntity>,
    benchmarks: List<BenchmarkResultEntity>,
    isBenchmarking: Boolean,
    benchmarkProgressText: String?,
    onSelectPreset: (OptimizerPreset) -> Unit,
    onToggleModule: (OptimizerModule) -> Unit,
    onToggleTargetPackage: (String) -> Unit,
    onSelectAllPackages: () -> Unit,
    onClearPackages: () -> Unit,
    onPreparePreview: () -> Unit,
    onStartOptimization: () -> Unit,
    onRestoreAllBackups: () -> Unit,
    onRunBenchmark: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSectionTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showHighRiskConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val filteredGames = remember(installedGames, searchQuery) {
        if (searchQuery.isBlank()) installedGames
        else installedGames.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
            it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Navigation Tabs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SecondaryTabRow(selectedTabIndex = selectedSectionTab) {
                Tab(
                    selected = selectedSectionTab == 0,
                    onClick = { selectedSectionTab = 0 },
                    text = { Text("Optimizer", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedSectionTab == 1,
                    onClick = { selectedSectionTab = 1 },
                    text = { Text("Cadangan (${backups.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedSectionTab == 2,
                    onClick = { selectedSectionTab = 2 },
                    text = { Text("Benchmark", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedSectionTab == 3,
                    onClick = { selectedSectionTab = 3 },
                    text = { Text("Riwayat", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedSectionTab) {
                0 -> {
                    // === OPTIMIZER MAIN TAB ===
                    item {
                        DeviceStatusCard(
                            isBridgeReady = isBridgeReady,
                            privilegeLabel = privilegeLabel,
                            telemetry = telemetry
                        )
                    }

                    item {
                        PresetSelectionCard(
                            selectedPreset = selectedPreset,
                            onSelectPreset = { preset ->
                                onSelectPreset(preset)
                            }
                        )
                    }

                    item {
                        ModuleToggleCard(
                            selectedModules = selectedModules,
                            onToggleModule = onToggleModule
                        )
                    }

                    item {
                        TargetGamesCard(
                            allGames = installedGames,
                            filteredGames = filteredGames,
                            targetPackages = targetPackages,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            onToggleTargetPackage = onToggleTargetPackage,
                            onSelectAllPackages = onSelectAllPackages,
                            onClearPackages = onClearPackages
                        )
                    }

                    item {
                        PreviewAndExecuteCard(
                            isBridgeReady = isBridgeReady,
                            selectedPreset = selectedPreset,
                            previewTweaks = previewTweaks,
                            isExecuting = isExecuting,
                            progressEvent = progressEvent,
                            runSummary = runSummary,
                            onPreparePreview = onPreparePreview,
                            onStartClick = {
                                if (selectedPreset == OptimizerPreset.PERFORMA_MAKSIMAL ||
                                    selectedModules.contains(OptimizerModule.BACKGROUND_CONTROL)
                                ) {
                                    showHighRiskConfirmDialog = true
                                } else {
                                    onStartOptimization()
                                }
                            },
                            onRestoreAllClick = onRestoreAllBackups
                        )
                    }
                }
                1 -> {
                    // === BACKUPS TAB ===
                    item {
                        BackupManagerSection(
                            backups = backups,
                            onRestoreAllClick = onRestoreAllBackups
                        )
                    }
                }
                2 -> {
                    // === BENCHMARK TAB ===
                    item {
                        BenchmarkSection(
                            installedGames = installedGames,
                            benchmarks = benchmarks,
                            isBenchmarking = isBenchmarking,
                            benchmarkProgressText = benchmarkProgressText,
                            onRunBenchmark = onRunBenchmark
                        )
                    }
                }
                3 -> {
                    // === LOGS TAB ===
                    item {
                        OptimizerLogSection(logs = logs)
                    }
                }
            }
        }
    }

    // High risk confirmation dialog for Max Performance / Background Control
    if (showHighRiskConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showHighRiskConfirmDialog = false },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Peringatan Performa Maksimal") },
            text = {
                Text(
                    "Mode Performa Maksimal membatasi aktivitas latar belakang termasuk beberapa proses Google Play Services (GMS). " +
                    "Hal ini dapat memengaruhi penerimaan notifikasi secara real-time dan lokasi latar belakang selama game berjalan.\n\n" +
                    "Semua perubahan dapat dipulihkan dalam 1-ketukan dari tombol 'Pulihkan Semua'."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHighRiskConfirmDialog = false
                        onStartOptimization()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Terapkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHighRiskConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun DeviceStatusCard(
    isBridgeReady: Boolean,
    privilegeLabel: String,
    telemetry: GameHardwareTelemetry
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isBridgeReady) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            1.dp,
            if (isBridgeReady) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isBridgeReady) Icons.Filled.CheckCircle else Icons.Filled.Error,
                        contentDescription = null,
                        tint = if (isBridgeReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DETEKSI PERANGKAT",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isBridgeReady) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = if (isBridgeReady) privilegeLabel else "Bridge Belum Siap",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = if (isBridgeReady) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Android Version", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("Model / Chipset", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Build.MODEL, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("Suhu Baterai", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${telemetry.batteryTempC}°C", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PresetSelectionCard(
    selectedPreset: OptimizerPreset,
    onSelectPreset: (OptimizerPreset) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("PILIH PRESET OPTIMASI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Pilih tingkat agresivitas pengoptimalan yang paling sesuai dengan kebutuhan Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                OptimizerPreset.entries.forEachIndexed { index, preset ->
                    SegmentedButton(
                        selected = selectedPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = OptimizerPreset.entries.size)
                    ) {
                        Text(preset.label, maxLines = 1)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (selectedPreset.risk) {
                    TweakRisk.LOW -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    TweakRisk.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    TweakRisk.HIGH -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (selectedPreset.risk) {
                            TweakRisk.LOW -> Icons.Filled.CheckCircle
                            TweakRisk.MEDIUM -> Icons.Filled.Tune
                            TweakRisk.HIGH -> Icons.Filled.Warning
                        },
                        contentDescription = null,
                        tint = when (selectedPreset.risk) {
                            TweakRisk.LOW -> MaterialTheme.colorScheme.primary
                            TweakRisk.MEDIUM -> MaterialTheme.colorScheme.secondary
                            TweakRisk.HIGH -> MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = selectedPreset.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            RiskBadge(risk = selectedPreset.risk)
                        }
                        Text(
                            text = selectedPreset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModuleToggleCard(
    selectedModules: Set<OptimizerModule>,
    onToggleModule: (OptimizerModule) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("MODUL FITUR (KUSTOMISASI)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Aktifkan atau nonaktifkan modul spesifik di bawah ini sesuai keinginan Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OptimizerModule.entries.forEach { module ->
                val isChecked = module in selectedModules
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(module.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(module.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = isChecked,
                        onCheckedChange = { onToggleModule(module) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetGamesCard(
    allGames: List<InstalledGameApp>,
    filteredGames: List<InstalledGameApp>,
    targetPackages: Set<String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onToggleTargetPackage: (String) -> Unit,
    onSelectAllPackages: () -> Unit,
    onClearPackages: () -> Unit
) {
    val selectedGames = remember(allGames, targetPackages) {
        allGames.filter { it.packageName in targetPackages }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "TARGET GAME (${targetPackages.size} terpilih)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Pilih game untuk Game Mode, FPS target, & kompilasi Dex",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    TextButton(onClick = onSelectAllPackages) { Text("Semua") }
                    TextButton(onClick = onClearPackages, enabled = targetPackages.isNotEmpty()) {
                        Text("Hapus")
                    }
                }
            }

            // Ringkasan game yang sedang dipilih (tetap terlihat meski kolom pencarian dipakai)
            if (selectedGames.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada game dipilih. Tweak khusus per-game akan otomatis dilewati (skipped) sampai Anda memilih minimal 1 game.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Daftar Target Aktif:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        selectedGames.forEach { game ->
                            FilterChip(
                                selected = true,
                                onClick = { onToggleTargetPackage(game.packageName) },
                                label = {
                                    Text(
                                        text = "${game.appName} (${game.packageName.substringAfterLast('.')})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Hapus ${game.appName}",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari nama game atau package...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filteredGames.isEmpty()) {
                Text(
                    "Tidak ada aplikasi game terpasang ditemukan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(filteredGames, key = { it.packageName }) { game ->
                        val isSelected = game.packageName in targetPackages
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleTargetPackage(game.packageName) },
                            label = { Text(game.appName) },
                            leadingIcon = {
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PreviewAndExecuteCard(
    isBridgeReady: Boolean,
    selectedPreset: OptimizerPreset,
    previewTweaks: List<Pair<TweakItem, String?>>,
    isExecuting: Boolean,
    progressEvent: GameOptimizerEngine.EngineProgressEvent?,
    runSummary: OptimizationRunSummary?,
    onPreparePreview: () -> Unit,
    onStartClick: () -> Unit,
    onRestoreAllClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PRATINJAU & EKSEKUSI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = onPreparePreview,
                    enabled = isBridgeReady && !isExecuting
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cek Nilai Asli")
                }
            }

            if (previewTweaks.isNotEmpty()) {
                Text(
                    "Daftar ${previewTweaks.size} tweak yang akan diterapkan (beserta tingkat risiko):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    previewTweaks.forEach { (tweak, currentVal) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(tweak.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    RiskBadge(risk = tweak.risk)
                                }
                                Text(tweak.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!currentVal.isNullOrBlank()) {
                                    Text(
                                        "Nilai saat ini: $currentVal",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live progress indicator
            if (isExecuting && progressEvent != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (progressEvent) {
                        is GameOptimizerEngine.EngineProgressEvent.ReadingOriginal -> {
                            Text("Membaca nilai asli (${progressEvent.stepIndex}/${progressEvent.totalSteps}): ${progressEvent.tweak.name}...", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(
                                progress = { progressEvent.stepIndex.toFloat() / progressEvent.totalSteps },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        is GameOptimizerEngine.EngineProgressEvent.ExecutingTweak -> {
                            Text("Menerapkan (${progressEvent.stepIndex}/${progressEvent.totalSteps}): ${progressEvent.tweak.name}...", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(
                                progress = { progressEvent.stepIndex.toFloat() / progressEvent.totalSteps },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        is GameOptimizerEngine.EngineProgressEvent.StepCompleted -> {
                            val res = progressEvent.result
                            val (statusIcon, statusTint, statusLabel) = when {
                                res.skipped -> Triple(Icons.Filled.SkipNext, MaterialTheme.colorScheme.tertiary, "Dilewati")
                                res.success -> Triple(Icons.Filled.CheckCircle, MaterialTheme.colorScheme.primary, "Berhasil")
                                else -> Triple(Icons.Filled.Error, MaterialTheme.colorScheme.error, "Gagal (exit=${res.exitCode})")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "${res.tweakName} -> $statusLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        else -> {}
                    }
                }
            }

            // Optimization summary
            if (runSummary != null && !isExecuting) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("RINGKASAN HASIL OPTIMASI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${runSummary.durationMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Tiga kolom metrik: Berhasil, Dilewati, Gagal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryMetricBadge(
                                label = "Berhasil",
                                count = runSummary.totalSuccess,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricBadge(
                                label = "Dilewati",
                                count = runSummary.totalSkipped,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricBadge(
                                label = "Gagal",
                                count = runSummary.totalFailed,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (runSummary.targetPackages.isNotEmpty()) {
                            Text(
                                text = "Target (${runSummary.targetPackages.size}): ${runSummary.targetPackages.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Rincian status per tweak
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            runSummary.results.forEach { res ->
                                val (icon, tint) = when {
                                    res.skipped -> Icons.Filled.SkipNext to MaterialTheme.colorScheme.tertiary
                                    res.success -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
                                    else -> Icons.Filled.Error to MaterialTheme.colorScheme.error
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = res.tweakName,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = when {
                                            res.skipped -> "Dilewati"
                                            res.success -> "OK"
                                            else -> "Exit ${res.exitCode}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = tint
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartClick,
                    enabled = isBridgeReady && !isExecuting,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isExecuting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Memproses...", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Terapkan Optimasi", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = onRestoreAllClick,
                    enabled = isBridgeReady && !isExecuting
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pulihkan Semua", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricBadge(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BackupManagerSection(
    backups: List<OptimizerBackupEntity>,
    onRestoreAllClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CADANGAN NILAI ASLI SISTEM", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Setiap setprop/settings disimpan sebelum diubah untuk keamanan penuh.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onRestoreAllClick, enabled = backups.isNotEmpty()) {
                    Text("Pulihkan (${backups.size})")
                }
            }

            if (backups.isEmpty()) {
                Text(
                    "Belum ada cadangan tersimpan. Jalankan optimasi untuk menyimpan nilai asli sistem.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    backups.forEach { backup ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(backup.key, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("Nilai asli: ${backup.originalValue}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                                Text("Preset: ${backup.preset}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BenchmarkSection(
    installedGames: List<InstalledGameApp>,
    benchmarks: List<BenchmarkResultEntity>,
    isBenchmarking: Boolean,
    benchmarkProgressText: String?,
    onRunBenchmark: (String, String) -> Unit,
    benchmarkLiveState: PrimeBenchmarkLiveState? = null,
    benchmarkDetails: Map<String, PrimeBenchmarkDetail> = emptyMap(),
    stressTestResult: PrimeStressTestResult? = null,
    hardwareInfo: PrimeHardwareInfo? = null,
    onRunStressTest: (String, String) -> Unit = { _, _ -> },
    onStopBenchmark: () -> Unit = {},
    onRefreshHardware: () -> Unit = {},
    onClearBenchmarks: () -> Unit = {}
) {
    val systemTargetPkg = "id.mizzxproject.prime.system"
    val targets = remember(installedGames) {
        if (installedGames.isNotEmpty()) {
            installedGames.map { it.packageName to it.appName } + (systemTargetPkg to "Sistem Umum")
        } else {
            listOf(systemTargetPkg to "Sistem Umum")
        }
    }
    var selectedGamePackage by remember(targets) {
        mutableStateOf(targets.firstOrNull()?.first ?: systemTargetPkg)
    }
    var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Quick, 1 = Stress 3m
    val selectedTarget = targets.firstOrNull { it.first == selectedGamePackage } ?: targets.first()
    val beforeDetail = benchmarkDetails[PrimeBenchmarkStore.keyFor(selectedTarget.first, "BEFORE")]
    val afterDetail = benchmarkDetails[PrimeBenchmarkStore.keyFor(selectedTarget.first, "AFTER")]
    val latestDetail = afterDetail ?: beforeDetail

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PRIME BENCHMARK SUITE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (benchmarks.isNotEmpty() || benchmarkDetails.isNotEmpty() || stressTestResult != null) {
                        TextButton(
                            onClick = onClearBenchmarks,
                            enabled = !isBenchmarking
                        ) {
                            Text("Reset Baseline", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    "Uji 5 pilar nyata (CPU Single/Multi, RAM, Storage I/O, GPU & 1% Low FPS, Termal) atau Stress Test 3 menit untuk melihat titik throttling.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedMode == 0,
                        onClick = { if (!isBenchmarking) selectedMode = 0 },
                        label = { Text("Quick Benchmark (~12s)") }
                    )
                    FilterChip(
                        selected = selectedMode == 1,
                        onClick = { if (!isBenchmarking) selectedMode = 1 },
                        label = { Text("Stress Test (3m)") }
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(targets) { (pkg, label) ->
                        FilterChip(
                            selected = pkg == selectedTarget.first,
                            onClick = { if (!isBenchmarking) selectedGamePackage = pkg },
                            label = { Text(label) }
                        )
                    }
                }

                if (isBenchmarking && benchmarkLiveState != null) {
                    BenchmarkStressArenaCard(liveState = benchmarkLiveState)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (selectedMode == 0) {
                                onRunBenchmark(selectedTarget.first, selectedTarget.second)
                            } else {
                                onRunStressTest(selectedTarget.first, selectedTarget.second)
                            }
                        },
                        enabled = !isBenchmarking,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isBenchmarking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(benchmarkProgressText ?: "Mengukur...")
                        } else {
                            Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            if (selectedMode == 0) {
                                val nextStage = if (beforeDetail == null) "BEFORE" else "AFTER"
                                Text("Mulai Benchmark ($nextStage)")
                            } else {
                                Text("Mulai Stress Test (3 Menit)")
                            }
                        }
                    }

                    if (isBenchmarking) {
                        OutlinedButton(onClick = onStopBenchmark) {
                            Text("Hentikan")
                        }
                    }
                }
            }
        }

        if (beforeDetail != null && afterDetail != null) {
            BenchmarkComparisonCard(
                title = selectedTarget.second,
                before = beforeDetail,
                after = afterDetail
            )
        }

        if (latestDetail != null) {
            BenchmarkScoreBreakdownCard(
                title = selectedTarget.second,
                detail = latestDetail
            )
        }

        if (stressTestResult != null) {
            StressTestSummaryCard(result = stressTestResult)
        }

        if (hardwareInfo != null) {
            HardwareInspectorCard(
                info = hardwareInfo,
                onRefresh = onRefreshHardware
            )
        }

        if (benchmarks.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Riwayat Pengujian Benchmark", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    benchmarks.take(8).forEach { b ->
                        val det = benchmarkDetails[PrimeBenchmarkStore.keyFor(b.packageName, b.stage)]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${b.appName} (${b.stage})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Avg: ${b.avgFps} FPS • Min: ${b.minFps} • Max: ${b.maxFps}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Drop: ${b.frameDrops} • Suhu: ${b.avgBatteryTempC}°C • Preset: ${b.preset}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (det != null) {
                                val grade = BenchmarkGrade.fromScore(det.totalScore)
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${det.totalScore}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "GRADE ${grade.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BenchmarkStressArenaCard(liveState: PrimeBenchmarkLiveState) {
    var tick by remember { mutableStateOf(0f) }
    LaunchedEffect(liveState.isStressRenderActive, liveState.phase) {
        while (true) {
            withFrameNanos { ns ->
                tick = (ns / 1_000_000_000f) * 2.2f
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A1118), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                liveState.phase.label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )
            Text(
                if (liveState.liveFps > 0f) "${liveState.liveFps.roundToInt()} FPS • ${liveState.liveTempC}°C"
                else "${liveState.liveTempC}°C",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB7C9D6)
            )
        }

        if (liveState.isStressRenderActive) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension * 0.36f
                for (r in 1..3) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.16f * r),
                        radius = radius * (r / 3f),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                }
                val vertices = 8
                val pts = (0 until vertices).map { i ->
                    val angle = tick + (i * (2f * Math.PI.toFloat() / vertices))
                    val wobble = 1f + 0.18f * sin(tick * 1.7f + i)
                    Offset(
                        cx + cos(angle) * radius * wobble,
                        cy + sin(angle) * radius * 0.72f * wobble
                    )
                }
                for (i in pts.indices) {
                    for (j in i + 1 until pts.size) {
                        drawLine(
                            color = if ((i + j) % 2 == 0) primaryColor.copy(alpha = 0.55f) else tertiaryColor.copy(alpha = 0.4f),
                            start = pts[i],
                            end = pts[j],
                            strokeWidth = 1.6f
                        )
                    }
                }
                for (p in 0 until 24) {
                    val pa = tick * 1.4f + p * 0.52f
                    val pr = radius * (0.35f + (p % 6) * 0.14f)
                    drawCircle(
                        color = tertiaryColor.copy(alpha = 0.75f),
                        radius = 2.6f,
                        center = Offset(cx + cos(pa) * pr * 1.35f, cy + sin(pa * 1.2f) * pr * 0.75f)
                    )
                }
            }
        }

        if (liveState.stressSamples.size >= 2) {
            StressCurveChart(samples = liveState.stressSamples)
        }

        LinearProgressIndicator(
            progress = { liveState.progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StressCurveChart(samples: List<StressSample>) {
    val fpsColor = MaterialTheme.colorScheme.primary
    val tempColor = MaterialTheme.colorScheme.error
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Kurva FPS (Hijau) vs Suhu °C (Merah)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB7C9D6))
            val last = samples.lastOrNull()
            if (last != null) {
                Text("${last.fps} FPS • ${last.tempC}°C", style = MaterialTheme.typography.labelSmall, color = fpsColor)
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .background(Color(0xFF070C12), RoundedCornerShape(8.dp))
        ) {
            if (samples.size < 2) return@Canvas
            val w = size.width
            val h = size.height
            val pad = 8f
            val minFps = (samples.minOf { it.fps } - 5f).coerceAtLeast(0f)
            val maxFps = (samples.maxOf { it.fps } + 5f).coerceAtLeast(minFps + 10f)
            val minTemp = (samples.minOf { it.tempC } - 2f).coerceAtLeast(20f)
            val maxTemp = (samples.maxOf { it.tempC } + 2f).coerceAtLeast(minTemp + 5f)

            val fpsPath = Path()
            val tempPath = Path()
            samples.forEachIndexed { idx, s ->
                val x = pad + (idx.toFloat() / (samples.size - 1).coerceAtLeast(1)) * (w - pad * 2)
                val fy = h - pad - ((s.fps - minFps) / (maxFps - minFps)) * (h - pad * 2)
                val ty = h - pad - ((s.tempC - minTemp) / (maxTemp - minTemp)) * (h - pad * 2)
                if (idx == 0) {
                    fpsPath.moveTo(x, fy)
                    tempPath.moveTo(x, ty)
                } else {
                    fpsPath.lineTo(x, fy)
                    tempPath.lineTo(x, ty)
                }
            }
            drawPath(fpsPath, color = fpsColor, style = Stroke(width = 3f))
            drawPath(tempPath, color = tempColor, style = Stroke(width = 2.4f))
        }
    }
}

@Composable
private fun StressTestSummaryCard(result: PrimeStressTestResult) {
    val accent = if (result.throttled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("HASIL THERMAL STRESS TEST (${result.appName})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        if (result.throttled) "Terdeteksi Thermal Throttling" else "Termal Stabil Tanpa Drop Ekstrem",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "${result.stabilityPercent}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
            if (result.samples.size >= 2) {
                StressCurveChart(samples = result.samples)
            }
            Text(
                "Avg: ${result.avgFps} FPS • Min: ${result.minFps} • Max: ${result.maxFps} • Suhu: ${result.startTempC}°C → Puncak ${result.peakTempC}°C",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HardwareInspectorCard(
    info: PrimeHardwareInfo,
    onRefresh: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("INFO HARDWARE & SENSOR", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onRefresh) {
                    Text("Segarkan Clock", style = MaterialTheme.typography.labelSmall)
                }
            }
            Text("${info.deviceModel} • ${info.androidVersion}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("SoC: ${info.socName} (${info.abi}) • ${info.cpuCores} Core", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("RAM: ${info.availRamMb} MB bebas / ${info.totalRamMb} MB • Layar: ${info.screenResolution} @ ${info.refreshRateHz} Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val freqsText = info.coreFreqsMhz.mapIndexed { idx, mhz ->
                if (mhz > 0) "C$idx:${mhz}MHz" else "C$idx:-"
            }.joinToString(" • ")
            Text("Clock CPU: $freqsText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                "Sensor: Gyro (${if (info.hasGyroscope) "Ada" else "Tidak"}) • Accel (${if (info.hasAccelerometer) "Ada" else "Tidak"}) • Magnet (${if (info.hasMagnetometer) "Ada" else "Tidak"})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BenchmarkComparisonCard(
    title: String,
    before: PrimeBenchmarkDetail,
    after: PrimeBenchmarkDetail
) {
    val scoreDiff = after.totalScore - before.totalScore
    val scorePct = if (before.totalScore > 0) ((scoreDiff.toFloat() / before.totalScore) * 100f).roundToInt() else 0
    val fpsDiff = ((after.avgFps - before.avgFps) * 10f).roundToInt() / 10f
    val lowDiff = ((after.onePercentLowFps - before.onePercentLowFps) * 10f).roundToInt() / 10f
    val tempDiff = ((after.endTempC - before.endTempC) * 10f).roundToInt() / 10f
    val positive = scoreDiff >= 0

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            (if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error).copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PERBANDINGAN BEFORE vs AFTER • $title", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = if (scorePct >= 0) "+$scorePct%" else "$scorePct%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Skor Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${before.totalScore} → ${after.totalScore}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Avg FPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${before.avgFps} → ${after.avgFps} (${if (fpsDiff >= 0) "+$fpsDiff" else "$fpsDiff"})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("1% Low FPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${before.onePercentLowFps} → ${after.onePercentLowFps} (${if (lowDiff >= 0) "+$lowDiff" else "$lowDiff"})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("Suhu Akhir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${before.endTempC}°C → ${after.endTempC}°C (${if (tempDiff >= 0) "+$tempDiff" else "$tempDiff"}°C)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun BenchmarkScoreBreakdownCard(
    title: String,
    detail: PrimeBenchmarkDetail
) {
    val grade = BenchmarkGrade.fromScore(detail.totalScore)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SKOR PRIME • $title (${detail.stage})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Grade ${grade.badge} (${grade.label}) • 1% Low ${detail.onePercentLowFps} FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "${detail.totalScore}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            BenchmarkPillarBar("CPU (${detail.cpuSingleScore} Single / ${detail.cpuMultiScore} Multi)", detail.cpuScore, 200_000f, MaterialTheme.colorScheme.primary)
            BenchmarkPillarBar("GPU & Frame Pacing", detail.gpuUxScore, 180_000f, MaterialTheme.colorScheme.secondary)
            BenchmarkPillarBar("Memori RAM (${detail.ramBandwidthMbPerSec} MB/s)", detail.memScore, 100_000f, MaterialTheme.colorScheme.tertiary)
            BenchmarkPillarBar("Storage I/O (R:${detail.storageReadMbPerSec} / W:${detail.storageWriteMbPerSec} MB/s)", detail.storageScore, 80_000f, MaterialTheme.colorScheme.secondary)
            BenchmarkPillarBar("Stabilitas Termal", detail.stabilityScore, 50_000f, MaterialTheme.colorScheme.primary)

            Text(
                "Frame Time: ${detail.avgFrameTimeMs} ms • Suhu: ${detail.startTempC}°C → ${detail.endTempC}°C • Drop: ${detail.frameDrops}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BenchmarkPillarBar(
    label: String,
    score: Int,
    referenceMax: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text("$score", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { (score / referenceMax).coerceIn(0.05f, 1f) },
            color = color,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun OptimizerLogSection(logs: List<OptimizerLogEntity>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("RIWAYAT OPTIMASI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (logs.isEmpty()) {
                Text("Belum ada riwayat eksekusi optimasi.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logs.forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Preset: ${log.preset}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("Berhasil: ${log.successCount}/${log.totalTweaks} • Gagal: ${log.failedCount}", style = MaterialTheme.typography.bodySmall)
                                Text("Durasi: ${log.durationMs}ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskBadge(risk: TweakRisk) {
    val bgColor = when (risk) {
        TweakRisk.LOW -> Color(0xFF1E3A1E)
        TweakRisk.MEDIUM -> Color(0xFF3A2E1E)
        TweakRisk.HIGH -> Color(0xFF3A1E1E)
    }
    val textColor = when (risk) {
        TweakRisk.LOW -> Color(0xFF81C784)
        TweakRisk.MEDIUM -> Color(0xFFFFB74D)
        TweakRisk.HIGH -> Color(0xFFE57373)
    }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = bgColor
    ) {
        Text(
            text = risk.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
