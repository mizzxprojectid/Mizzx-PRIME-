package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tweak.DeviceTweakCompatibility
import com.example.tweak.LightModeScale
import com.example.tweak.SupportStatus
import com.example.tweak.TextureCompatibilityChecker
import com.example.tweak.TextureLevel
import com.example.tweak.TextureSessionProfile
import com.example.tweak.TextureTarget
import com.example.tweak.TextureTweakManager
import com.example.tweak.TextureVerifyResult
import com.example.tweak.TextureVerifier
import com.example.tweak.VerifyState
import com.example.ui.theme.PrimeBadge
import com.example.ui.theme.PrimeCard
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────
// Kartu menu di layar Feature
// ─────────────────────────────────────────────────────────────
@Composable
fun TextureFeatureMenuCard(
    activeStatus: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    PrimeCard(
        modifier = Modifier.fillMaxWidth(),
        accent = cs.primary,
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
                    .background(cs.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = "Tekstur Game",
                    tint = cs.primary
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
                        text = "Tekstur & Mode Ringan",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    PrimeBadge("PRIME+")
                }
                Text(
                    text = "Ubah tekstur game jadi kotak-kotak ringan (LOD Bias) • $activeStatus",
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

// ─────────────────────────────────────────────────────────────
// Layar utama Tekstur & Mode Ringan
// Struktur: Header → Tab → (konten scroll) → Bar aksi tetap di bawah
// ─────────────────────────────────────────────────────────────
@Composable
fun TextureTweakScreen(
    targetGameName: String,
    targetPackageName: String,
    onBack: () -> Unit,
    availableTargets: List<TextureTarget> = emptyList(),
    sessionProfile: TextureSessionProfile = TextureSessionProfile(),
    onSessionProfileChange: (TextureSessionProfile) -> Unit = {},
    isBridgeReady: Boolean = true,
    isExecuting: Boolean = false,
    executeShellAndGetOutput: suspend (String) -> String = { "" },
    onExecuteShellCommands: (commands: List<String>, restartGame: Boolean) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    // State Kompatibilitas Perangkat
    var compatInfo by remember { mutableStateOf<DeviceTweakCompatibility?>(null) }

    // Tab: 0 = Tekstur, 1 = Mode Ringan
    var selectedTab by remember {
        mutableIntStateOf(if (sessionProfile.isNonDefault && !sessionProfile.textureEnabled) 1 else 0)
    }

    // State Tekstur (dipulihkan dari sessionProfile bila sudah pernah disimpan)
    val hasSavedProfile = sessionProfile.isNonDefault || sessionProfile.enabled
    val initialLevelIdx = if (hasSavedProfile) {
        TextureLevel.entries.indexOfFirst { abs(it.lodBias - sessionProfile.lodBias) < 0.1f }
            .takeIf { it >= 0 } ?: 3
    } else 3
    var sliderIndex by remember { mutableFloatStateOf(initialLevelIdx.toFloat()) }
    var sharpPixel by remember { mutableStateOf(if (hasSavedProfile) sessionProfile.sharpPixel else true) }
    var hardMipBoundary by remember { mutableStateOf(if (hasSavedProfile) sessionProfile.hardMipBoundary else true) }
    var activePreset by remember {
        mutableStateOf(
            if (!hasSavedProfile) "Kotak Total"
            else when {
                initialLevelIdx == 0 && !sessionProfile.sharpPixel && !sessionProfile.hardMipBoundary -> "Asli"
                initialLevelIdx == 1 && !sessionProfile.sharpPixel && !sessionProfile.hardMipBoundary -> "Halus"
                initialLevelIdx == 2 && sessionProfile.sharpPixel && !sessionProfile.hardMipBoundary -> "Retro"
                initialLevelIdx == 3 && sessionProfile.sharpPixel && sessionProfile.hardMipBoundary -> "Kotak Total"
                else -> "Kustom"
            }
        )
    }
    var enableForTargetGame by remember { mutableStateOf(true) }

    // Target game: bisa satu game (FF ori / FF MAX / lainnya) atau FF ori + FF MAX sekaligus
    val targetOptions = remember(availableTargets, targetPackageName, targetGameName) {
        val base = availableTargets.toMutableList()
        if (base.none { it.packageName == targetPackageName }) {
            base.add(0, TextureTarget(targetPackageName, targetGameName))
        }
        // Free Fire paling depan, lalu game dikenal, lalu aplikasi lain (belum teruji)
        base.sortedWith(
            compareBy(
                { if (it.packageName in TextureTweakManager.FREE_FIRE_PACKAGES) 0 else if (it.isKnownGame) 1 else 2 },
                { it.appName.lowercase() }
            )
        )
    }
    val hasBothFreeFire = TextureTweakManager.FREE_FIRE_PACKAGES.all { ff ->
        targetOptions.any { it.packageName == ff }
    }
    var selectedPackages by remember {
        mutableStateOf(
            sessionProfile.packages.takeIf { it.isNotEmpty() }?.toList()
                ?: listOf(targetPackageName)
        )
    }
    val selectedGameLabel = when {
        selectedPackages.size > 1 &&
            selectedPackages.toSet() == TextureTweakManager.FREE_FIRE_PACKAGES.toSet() ->
            "Free Fire + Free Fire MAX"
        selectedPackages.size > 1 -> "${selectedPackages.size} aplikasi dipilih"
        else -> targetOptions.firstOrNull { it.packageName == selectedPackages.first() }?.appName
            ?: targetGameName
    }
    // Chip cepat = game dikenal + aplikasi lain yang sedang dipilih lewat pencarian
    val chipTargets = targetOptions.filter { it.isKnownGame || it.packageName in selectedPackages }
    val unverifiedSelected = targetOptions.filter { !it.isKnownGame && it.packageName in selectedPackages }
    var showAllApps by remember { mutableStateOf(false) }
    var appQuery by remember { mutableStateOf("") }
    var verifyResult by remember { mutableStateOf<TextureVerifyResult?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // State Mode Ringan (default NORMAL agar tab Tekstur tidak diam-diam melakukan downscale)
    var selectedScale by remember {
        mutableStateOf(
            if (hasSavedProfile) {
                LightModeScale.entries.minByOrNull { abs(it.scaleFactor - sessionProfile.renderScale) }
                    ?: LightModeScale.NORMAL
            } else {
                LightModeScale.NORMAL
            }
        )
    }

    // Jalankan deteksi GPU/ANGLE saat layar dibuka & ulangi otomatis bila koneksi Shell berubah
    LaunchedEffect(isBridgeReady) {
        val result = TextureCompatibilityChecker.checkCompatibility(
            context = context,
            runShell = executeShellAndGetOutput
        )
        compatInfo = result
        if (result.status == SupportStatus.LIGHT_MODE_ONLY && !result.canUseTextureTweak && result.canUseLightMode) {
            selectedTab = 1 // Otomatis masuk ke Mode Ringan pada GPU Mali / Non-Adreno
            if (!hasSavedProfile && selectedScale == LightModeScale.NORMAL) {
                selectedScale = LightModeScale.HEMAT
            }
        }
    }

    val canUseTexture = compatInfo?.canUseTextureTweak ?: true
    val canUseLight = compatInfo?.canUseLightMode ?: true
    val isCurrentTabAllowed = if (selectedTab == 0) canUseTexture else canUseLight

    val levels = TextureLevel.entries
    val currentLevel = levels[sliderIndex.roundToInt().coerceIn(0, levels.lastIndex)]

    // Profil dari pengaturan di layar saat ini (sama persis dengan yang dikirim tombol Simpan)
    val useTextureNow = canUseTexture && selectedTab == 0
    fun buildSessionProfile(enabled: Boolean): TextureSessionProfile {
        val on = enableForTargetGame
        val level = if (on) currentLevel else TextureLevel.ASLI
        return TextureSessionProfile(
            enabled = enabled,
            packages = selectedPackages.toSet(),
            textureEnabled = useTextureNow,
            lodBias = if (useTextureNow) level.lodBias else 0f,
            sharpPixel = useTextureNow && on && sharpPixel,
            hardMipBoundary = useTextureNow && on && hardMipBoundary,
            renderScale = if (on && canUseLight) selectedScale.scaleFactor else 1f
        )
    }

    val configuration = LocalConfiguration.current
    val isWideLandscape = configuration.screenWidthDp >= 560

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            text = "Tekstur & Mode Ringan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedGameLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier
                            .widthIn(min = 240.dp, max = 330.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TabChip(
                            modifier = Modifier.weight(1f),
                            selected = selectedTab == 0,
                            label = if (canUseTexture) "Tekstur" else "Terkunci",
                            icon = if (canUseTexture) Icons.Rounded.GridView else Icons.Rounded.Lock,
                            onClick = { selectedTab = 0 }
                        )
                        TabChip(
                            modifier = Modifier.weight(1f),
                            selected = selectedTab == 1,
                            label = "Mode Ringan",
                            icon = Icons.Rounded.Bolt,
                            onClick = { selectedTab = 1 }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(42.dp)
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
                            text = "Tekstur & Mode Ringan",
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface
                        )
                        Text(
                            text = selectedGameLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainerHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TabChip(
                        modifier = Modifier.weight(1f),
                        selected = selectedTab == 0,
                        label = if (canUseTexture) "Tekstur" else "Tekstur (Terkunci)",
                        icon = if (canUseTexture) Icons.Rounded.GridView else Icons.Rounded.Lock,
                        onClick = { selectedTab = 0 }
                    )
                    TabChip(
                        modifier = Modifier.weight(1f),
                        selected = selectedTab == 1,
                        label = "Mode Ringan",
                        icon = Icons.Rounded.Bolt,
                        onClick = { selectedTab = 1 }
                    )
                }
            }

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (selectedTab == 0) {
                        Column(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
            // Banner Status GPU / Kompatibilitas
            compatInfo?.let { info ->
                if (info.status != SupportStatus.FULL_SUPPORT) {
                    val bannerColor = when (info.status) {
                        SupportStatus.LIGHT_MODE_ONLY -> cs.secondary
                        SupportStatus.SHELL_OFFLINE -> cs.tertiary
                        else -> cs.error
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = bannerColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = info.statusTitle,
                                color = bannerColor,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = info.statusMessage,
                                color = cs.onSurface.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }


                            Box(modifier = Modifier.alpha(if (canUseTexture) 1f else 0.45f)) {
                    InteractiveBeforeAfterPreview(
                        levelIndex = sliderIndex.roundToInt(),
                        sharpPixel = sharpPixel
                    )
                            }
            // Info catatan
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "• Diubah waktu lagi main? Tutup game lalu buka lagi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    "• Paling kelihatan kalau grafis game di setelan paling rendah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                // === TAB 1: PENGATURAN TEKSTUR (TERKUNCI OTOMATIS DI GPU MALI) ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (canUseTexture) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {


                    // Preset cepat
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionLabel("Preset cepat")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Halus", "Retro", "Kotak Total", "Kustom").forEach { preset ->
                                    val isSelected = activePreset == preset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) cs.primary
                                                else cs.surfaceContainerHighest
                                            )
                                            .clickable(enabled = canUseTexture) {
                                                activePreset = preset
                                                when (preset) {
                                                    "Halus" -> { sliderIndex = 1f; sharpPixel = false; hardMipBoundary = false }
                                                    "Retro" -> { sliderIndex = 2f; sharpPixel = true; hardMipBoundary = false }
                                                    "Kotak Total" -> { sliderIndex = 3f; sharpPixel = true; hardMipBoundary = true }
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset,
                                            color = if (isSelected) cs.onPrimary else cs.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detail tekstur + opsi
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Detail Tekstur",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    currentLevel.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.primary
                                )
                            }

                            Slider(
                                value = sliderIndex,
                                onValueChange = {
                                    sliderIndex = it
                                    activePreset = "Kustom"
                                },
                                enabled = canUseTexture,
                                valueRange = 0f..4f,
                                steps = 3,
                                colors = SliderDefaults.colors(
                                    thumbColor = cs.primary,
                                    activeTrackColor = cs.primary,
                                    inactiveTrackColor = cs.surfaceContainerHighest
                                )
                            )

                            HorizontalDivider(
                                color = cs.outline.copy(alpha = 0.35f),
                                modifier = Modifier.padding(vertical = 6.dp)
                            )

                            TweakSwitchRow(
                                title = "Piksel Tajam",
                                desc = "Tepi tekstur kotak-kotak. Matikan untuk efek buram halus.",
                                checked = sharpPixel,
                                enabled = canUseTexture,
                                onCheckedChange = { sharpPixel = it; activePreset = "Kustom" }
                            )
                            TweakSwitchRow(
                                title = "Batas Jarak Tegas",
                                desc = "Perpindahan detail dekat-jauh jadi patah-patah.",
                                checked = hardMipBoundary,
                                enabled = canUseTexture,
                                onCheckedChange = { hardMipBoundary = it; activePreset = "Kustom" }
                            )
                        }
                    }
                }

            // ── Target game (satu kartu: pilih + aktifkan) ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.secondary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionLabel("Target game")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasBothFreeFire) {
                            val bothSelected =
                                selectedPackages.toSet() == TextureTweakManager.FREE_FIRE_PACKAGES.toSet()
                            TargetChip(
                                label = "FF + FF MAX",
                                selected = bothSelected,
                                onClick = { selectedPackages = TextureTweakManager.FREE_FIRE_PACKAGES }
                            )
                        }
                        chipTargets.forEach { option ->
                            TargetChip(
                                label = option.appName,
                                selected = selectedPackages.size == 1 &&
                                    selectedPackages.first() == option.packageName,
                                onClick = { selectedPackages = listOf(option.packageName) }
                            )
                        }
                    }

                    TextButton(onClick = { showAllApps = !showAllApps }) {
                        Text(
                            if (showAllApps) "Sembunyikan daftar aplikasi" else "Cari game / aplikasi lain…",
                            fontSize = 12.sp
                        )
                    }
                    if (showAllApps) {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            singleLine = true,
                            label = { Text("Nama atau package") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val query = appQuery.trim()
                        val filtered = remember(targetOptions, query) {
                            targetOptions
                                .filter {
                                    query.isEmpty() ||
                                        it.appName.contains(query, ignoreCase = true) ||
                                        it.packageName.contains(query, ignoreCase = true)
                                }
                                .sortedBy { it.appName.lowercase() }
                        }
                        filtered.take(25).forEach { app ->
                            AppPickRow(
                                app = app,
                                checked = app.packageName in selectedPackages,
                                onToggle = {
                                    selectedPackages = if (app.packageName in selectedPackages) {
                                        // Minimal satu aplikasi harus tetap terpilih
                                        if (selectedPackages.size > 1) selectedPackages - app.packageName
                                        else selectedPackages
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                            )
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                "Tidak ada aplikasi yang cocok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        } else if (filtered.size > 25) {
                            Text(
                                "Menampilkan 25 dari ${filtered.size}. Ketik untuk mempersempit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    if (unverifiedSelected.isNotEmpty()) {
                        Text(
                            "Belum teruji: ${unverifiedSelected.joinToString { it.appName }}. " +
                                "Efeknya bisa berbeda atau tidak terlihat; cek langsung di dalam game.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.tertiary
                        )
                    }

                    HorizontalDivider(color = cs.outline.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedGameLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                "Aktifkan untuk $selectedGameLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = enableForTargetGame,
                            enabled = isCurrentTabAllowed,
                            onCheckedChange = { enableForTargetGame = it },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = cs.onPrimary
                            )
                        )
                    }
                }
            }


            // ── Otomatis per sesi ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.tertiary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("Otomatis per sesi")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pasang saat game dibuka, kembalikan saat ditutup",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                if (sessionProfile.enabled) {
                                    "Aktif untuk " + sessionProfile.packages.joinToString { pkg ->
                                        targetOptions.firstOrNull { it.packageName == pkg }?.appName ?: pkg
                                    }
                                } else {
                                    "Mati. Setelan tidak tertinggal di aplikasi lain."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sessionProfile.enabled,
                            enabled = isCurrentTabAllowed,
                            onCheckedChange = { checked ->
                                onSessionProfileChange(
                                    if (checked) buildSessionProfile(true)
                                    else sessionProfile.copy(enabled = false)
                                )

                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = cs.onPrimary
                            )
                        )
                    }

                    Text(
                        "Saat game dibuka lewat GAME PRIME, setelan dipasang sebelum game mulai " +
                            "dan dikembalikan otomatis saat sesi GAME PRIME ditutup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }


            // ── Periksa hasil ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("Periksa hasil")
                    Text(
                        "Membaca balik nilai di sistem untuk $selectedGameLabel dan membandingkannya dengan pengaturan di layar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isVerifying = true
                                val expected = buildSessionProfile(true)
                                verifyResult = TextureVerifier.verify(
                                    packages = selectedPackages,
                                    textureEnabled = expected.textureEnabled,
                                    lodBias = expected.lodBias,
                                    renderScale = expected.renderScale,
                                    expectActive = enableForTargetGame && expected.isNonDefault,
                                    runShell = executeShellAndGetOutput,
                                    sharpPixel = expected.sharpPixel,
                                    hardMipBoundary = expected.hardMipBoundary
                                )
                                isVerifying = false
                            }
                        },
                        enabled = !isVerifying && !isExecuting,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        Text(
                            if (isVerifying) "Memeriksa…" else if (isExecuting) "Menunggu perintah selesai…" else "Periksa sekarang",
                            color = cs.onSurface,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                    verifyResult?.let { res ->
                        res.lines.forEach { line ->
                            val mark = when (line.state) {
                                VerifyState.OK -> "✔"
                                VerifyState.MISMATCH -> "✖"
                                VerifyState.UNKNOWN -> "?"
                            }
                            val color = when (line.state) {
                                VerifyState.OK -> cs.primary
                                VerifyState.MISMATCH -> cs.error
                                VerifyState.UNKNOWN -> cs.onSurfaceVariant
                            }
                            Text(
                                "$mark ${line.label}: ${line.detail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = color
                            )
                        }
                        Text(
                            when {
                                res.hasMismatch ->
                                    "Ada nilai yang tidak sesuai. Tekan Simpan lalu periksa lagi. " +
                                        "Bila tetap berbeda, ROM mungkin memblokir perintah ini."
                                res.allOk ->
                                    "Nilai terpasang di sistem. Efek visualnya tetap perlu dilihat langsung di game."
                                else ->
                                    "Sebagian nilai tidak bisa dibaca di ROM ini, jadi tidak dapat dipastikan."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }


                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
            // Banner Status GPU / Kompatibilitas
            compatInfo?.let { info ->
                if (info.status != SupportStatus.FULL_SUPPORT) {
                    val bannerColor = when (info.status) {
                        SupportStatus.LIGHT_MODE_ONLY -> cs.secondary
                        SupportStatus.SHELL_OFFLINE -> cs.tertiary
                        else -> cs.error
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = bannerColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = info.statusTitle,
                                color = bannerColor,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = info.statusMessage,
                                color = cs.onSurface.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }



                // === TAB 2: MODE RINGAN (AKTIF OTOMATIS UNTUK GPU MALI & ADRENO) ===
                SectionLabel("Skala resolusi render")
                LightModeScale.entries.forEach { scaleOption ->
                    val selected = selectedScale == scaleOption
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canUseLight) { selectedScale = scaleOption },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) cs.primary.copy(alpha = 0.10f) else cs.surfaceContainerHigh,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) cs.primary else cs.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    scaleOption.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    scaleOption.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = selected,
                                enabled = canUseLight,
                                onClick = { selectedScale = scaleOption },
                                colors = RadioButtonDefaults.colors(selectedColor = cs.primary)
                            )
                        }
                    }
                }
            
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
            // ── Target game (satu kartu: pilih + aktifkan) ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.secondary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionLabel("Target game")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasBothFreeFire) {
                            val bothSelected =
                                selectedPackages.toSet() == TextureTweakManager.FREE_FIRE_PACKAGES.toSet()
                            TargetChip(
                                label = "FF + FF MAX",
                                selected = bothSelected,
                                onClick = { selectedPackages = TextureTweakManager.FREE_FIRE_PACKAGES }
                            )
                        }
                        chipTargets.forEach { option ->
                            TargetChip(
                                label = option.appName,
                                selected = selectedPackages.size == 1 &&
                                    selectedPackages.first() == option.packageName,
                                onClick = { selectedPackages = listOf(option.packageName) }
                            )
                        }
                    }

                    TextButton(onClick = { showAllApps = !showAllApps }) {
                        Text(
                            if (showAllApps) "Sembunyikan daftar aplikasi" else "Cari game / aplikasi lain…",
                            fontSize = 12.sp
                        )
                    }
                    if (showAllApps) {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            singleLine = true,
                            label = { Text("Nama atau package") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val query = appQuery.trim()
                        val filtered = remember(targetOptions, query) {
                            targetOptions
                                .filter {
                                    query.isEmpty() ||
                                        it.appName.contains(query, ignoreCase = true) ||
                                        it.packageName.contains(query, ignoreCase = true)
                                }
                                .sortedBy { it.appName.lowercase() }
                        }
                        filtered.take(25).forEach { app ->
                            AppPickRow(
                                app = app,
                                checked = app.packageName in selectedPackages,
                                onToggle = {
                                    selectedPackages = if (app.packageName in selectedPackages) {
                                        // Minimal satu aplikasi harus tetap terpilih
                                        if (selectedPackages.size > 1) selectedPackages - app.packageName
                                        else selectedPackages
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                            )
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                "Tidak ada aplikasi yang cocok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        } else if (filtered.size > 25) {
                            Text(
                                "Menampilkan 25 dari ${filtered.size}. Ketik untuk mempersempit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    if (unverifiedSelected.isNotEmpty()) {
                        Text(
                            "Belum teruji: ${unverifiedSelected.joinToString { it.appName }}. " +
                                "Efeknya bisa berbeda atau tidak terlihat; cek langsung di dalam game.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.tertiary
                        )
                    }

                    HorizontalDivider(color = cs.outline.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedGameLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                "Aktifkan untuk $selectedGameLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = enableForTargetGame,
                            enabled = isCurrentTabAllowed,
                            onCheckedChange = { enableForTargetGame = it },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = cs.onPrimary
                            )
                        )
                    }
                }
            }


            // ── Otomatis per sesi ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.tertiary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("Otomatis per sesi")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pasang saat game dibuka, kembalikan saat ditutup",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                if (sessionProfile.enabled) {
                                    "Aktif untuk " + sessionProfile.packages.joinToString { pkg ->
                                        targetOptions.firstOrNull { it.packageName == pkg }?.appName ?: pkg
                                    }
                                } else {
                                    "Mati. Setelan tidak tertinggal di aplikasi lain."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sessionProfile.enabled,
                            enabled = isCurrentTabAllowed,
                            onCheckedChange = { checked ->
                                onSessionProfileChange(
                                    if (checked) buildSessionProfile(true)
                                    else sessionProfile.copy(enabled = false)
                                )

                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = cs.onPrimary
                            )
                        )
                    }

                    Text(
                        "Saat game dibuka lewat GAME PRIME, setelan dipasang sebelum game mulai " +
                            "dan dikembalikan otomatis saat sesi GAME PRIME ditutup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }


            // ── Periksa hasil ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("Periksa hasil")
                    Text(
                        "Membaca balik nilai di sistem untuk $selectedGameLabel dan membandingkannya dengan pengaturan di layar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isVerifying = true
                                val expected = buildSessionProfile(true)
                                verifyResult = TextureVerifier.verify(
                                    packages = selectedPackages,
                                    textureEnabled = expected.textureEnabled,
                                    lodBias = expected.lodBias,
                                    renderScale = expected.renderScale,
                                    expectActive = enableForTargetGame && expected.isNonDefault,
                                    runShell = executeShellAndGetOutput,
                                    sharpPixel = expected.sharpPixel,
                                    hardMipBoundary = expected.hardMipBoundary
                                )
                                isVerifying = false
                            }
                        },
                        enabled = !isVerifying && !isExecuting,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        Text(
                            if (isVerifying) "Memeriksa…" else if (isExecuting) "Menunggu perintah selesai…" else "Periksa sekarang",
                            color = cs.onSurface,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                    verifyResult?.let { res ->
                        res.lines.forEach { line ->
                            val mark = when (line.state) {
                                VerifyState.OK -> "✔"
                                VerifyState.MISMATCH -> "✖"
                                VerifyState.UNKNOWN -> "?"
                            }
                            val color = when (line.state) {
                                VerifyState.OK -> cs.primary
                                VerifyState.MISMATCH -> cs.error
                                VerifyState.UNKNOWN -> cs.onSurfaceVariant
                            }
                            Text(
                                "$mark ${line.label}: ${line.detail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = color
                            )
                        }
                        Text(
                            when {
                                res.hasMismatch ->
                                    "Ada nilai yang tidak sesuai. Tekan Simpan lalu periksa lagi. " +
                                        "Bila tetap berbeda, ROM mungkin memblokir perintah ini."
                                res.allOk ->
                                    "Nilai terpasang di sistem. Efek visualnya tetap perlu dilihat langsung di game."
                                else ->
                                    "Sebagian nilai tidak bisa dibaca di ROM ini, jadi tidak dapat dipastikan."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }


            // Info catatan
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "• Diubah waktu lagi main? Tutup game lalu buka lagi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    "• Paling kelihatan kalau grafis game di setelan paling rendah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
            // Banner Status GPU / Kompatibilitas
            compatInfo?.let { info ->
                if (info.status != SupportStatus.FULL_SUPPORT) {
                    val bannerColor = when (info.status) {
                        SupportStatus.LIGHT_MODE_ONLY -> cs.secondary
                        SupportStatus.SHELL_OFFLINE -> cs.tertiary
                        else -> cs.error
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = bannerColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = info.statusTitle,
                                color = bannerColor,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = info.statusMessage,
                                color = cs.onSurface.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }


                    if (selectedTab == 0) {

                // === TAB 1: PENGATURAN TEKSTUR (TERKUNCI OTOMATIS DI GPU MALI) ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (canUseTexture) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InteractiveBeforeAfterPreview(
                        levelIndex = sliderIndex.roundToInt(),
                        sharpPixel = sharpPixel
                    )

                    // Preset cepat
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionLabel("Preset cepat")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Halus", "Retro", "Kotak Total", "Kustom").forEach { preset ->
                                    val isSelected = activePreset == preset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) cs.primary
                                                else cs.surfaceContainerHighest
                                            )
                                            .clickable(enabled = canUseTexture) {
                                                activePreset = preset
                                                when (preset) {
                                                    "Halus" -> { sliderIndex = 1f; sharpPixel = false; hardMipBoundary = false }
                                                    "Retro" -> { sliderIndex = 2f; sharpPixel = true; hardMipBoundary = false }
                                                    "Kotak Total" -> { sliderIndex = 3f; sharpPixel = true; hardMipBoundary = true }
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset,
                                            color = if (isSelected) cs.onPrimary else cs.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detail tekstur + opsi
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Detail Tekstur",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    currentLevel.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.primary
                                )
                            }

                            Slider(
                                value = sliderIndex,
                                onValueChange = {
                                    sliderIndex = it
                                    activePreset = "Kustom"
                                },
                                enabled = canUseTexture,
                                valueRange = 0f..4f,
                                steps = 3,
                                colors = SliderDefaults.colors(
                                    thumbColor = cs.primary,
                                    activeTrackColor = cs.primary,
                                    inactiveTrackColor = cs.surfaceContainerHighest
                                )
                            )

                            HorizontalDivider(
                                color = cs.outline.copy(alpha = 0.35f),
                                modifier = Modifier.padding(vertical = 6.dp)
                            )

                            TweakSwitchRow(
                                title = "Piksel Tajam",
                                desc = "Tepi tekstur kotak-kotak. Matikan untuk efek buram halus.",
                                checked = sharpPixel,
                                enabled = canUseTexture,
                                onCheckedChange = { sharpPixel = it; activePreset = "Kustom" }
                            )
                            TweakSwitchRow(
                                title = "Batas Jarak Tegas",
                                desc = "Perpindahan detail dekat-jauh jadi patah-patah.",
                                checked = hardMipBoundary,
                                enabled = canUseTexture,
                                onCheckedChange = { hardMipBoundary = it; activePreset = "Kustom" }
                            )
                        }
                    }
                }

                    } else {

                // === TAB 2: MODE RINGAN (AKTIF OTOMATIS UNTUK GPU MALI & ADRENO) ===
                SectionLabel("Skala resolusi render")
                LightModeScale.entries.forEach { scaleOption ->
                    val selected = selectedScale == scaleOption
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canUseLight) { selectedScale = scaleOption },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) cs.primary.copy(alpha = 0.10f) else cs.surfaceContainerHigh,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) cs.primary else cs.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    scaleOption.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    scaleOption.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = selected,
                                enabled = canUseLight,
                                onClick = { selectedScale = scaleOption },
                                colors = RadioButtonDefaults.colors(selectedColor = cs.primary)
                            )
                        }
                    }
                }
            
                    }
            // ── Target game (satu kartu: pilih + aktifkan) ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.secondary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionLabel("Target game")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasBothFreeFire) {
                            val bothSelected =
                                selectedPackages.toSet() == TextureTweakManager.FREE_FIRE_PACKAGES.toSet()
                            TargetChip(
                                label = "FF + FF MAX",
                                selected = bothSelected,
                                onClick = { selectedPackages = TextureTweakManager.FREE_FIRE_PACKAGES }
                            )
                        }
                        chipTargets.forEach { option ->
                            TargetChip(
                                label = option.appName,
                                selected = selectedPackages.size == 1 &&
                                    selectedPackages.first() == option.packageName,
                                onClick = { selectedPackages = listOf(option.packageName) }
                            )
                        }
                    }

                    TextButton(onClick = { showAllApps = !showAllApps }) {
                        Text(
                            if (showAllApps) "Sembunyikan daftar aplikasi" else "Cari game / aplikasi lain…",
                            fontSize = 12.sp
                        )
                    }
                    if (showAllApps) {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            singleLine = true,
                            label = { Text("Nama atau package") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val query = appQuery.trim()
                        val filtered = remember(targetOptions, query) {
                            targetOptions
                                .filter {
                                    query.isEmpty() ||
                                        it.appName.contains(query, ignoreCase = true) ||
                                        it.packageName.contains(query, ignoreCase = true)
                                }
                                .sortedBy { it.appName.lowercase() }
                        }
                        filtered.take(25).forEach { app ->
                            AppPickRow(
                                app = app,
                                checked = app.packageName in selectedPackages,
                                onToggle = {
                                    selectedPackages = if (app.packageName in selectedPackages) {
                                        // Minimal satu aplikasi harus tetap terpilih
                                        if (selectedPackages.size > 1) selectedPackages - app.packageName
                                        else selectedPackages
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                            )
                        }
                        if (filtered.isEmpty()) {
                            Text(
                                "Tidak ada aplikasi yang cocok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        } else if (filtered.size > 25) {
                            Text(
                                "Menampilkan 25 dari ${filtered.size}. Ketik untuk mempersempit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    if (unverifiedSelected.isNotEmpty()) {
                        Text(
                            "Belum teruji: ${unverifiedSelected.joinToString { it.appName }}. " +
                                "Efeknya bisa berbeda atau tidak terlihat; cek langsung di dalam game.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.tertiary
                        )
                    }

                    HorizontalDivider(color = cs.outline.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedGameLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                "Aktifkan untuk $selectedGameLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = enableForTargetGame,
                            enabled = isCurrentTabAllowed,
                            onCheckedChange = { enableForTargetGame = it },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = cs.onPrimary
                            )
                        )
                    }
                }
            }


            // ── Otomatis per sesi ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.tertiary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("Otomatis per sesi")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pasang saat game dibuka, kembalikan saat ditutup",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                if (sessionProfile.enabled) {
                                    "Aktif untuk " + sessionProfile.packages.joinToString { pkg ->
                                        targetOptions.firstOrNull { it.packageName == pkg }?.appName ?: pkg
                                    }
                                } else {
                                    "Mati. Setelan tidak tertinggal di aplikasi lain."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sessionProfile.enabled,
                            enabled = isCurrentTabAllowed,
                            onCheckedChange = { checked ->
                                onSessionProfileChange(
                                    if (checked) buildSessionProfile(true)
                                    else sessionProfile.copy(enabled = false)
                                )

                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = cs.primary,
                                checkedThumbColor = cs.onPrimary
                            )
                        )
                    }

                    Text(
                        "Saat game dibuka lewat GAME PRIME, setelan dipasang sebelum game mulai " +
                            "dan dikembalikan otomatis saat sesi GAME PRIME ditutup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }


            // ── Periksa hasil ──
            PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cs.primary) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("Periksa hasil")
                    Text(
                        "Membaca balik nilai di sistem untuk $selectedGameLabel dan membandingkannya dengan pengaturan di layar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isVerifying = true
                                val expected = buildSessionProfile(true)
                                verifyResult = TextureVerifier.verify(
                                    packages = selectedPackages,
                                    textureEnabled = expected.textureEnabled,
                                    lodBias = expected.lodBias,
                                    renderScale = expected.renderScale,
                                    expectActive = enableForTargetGame && expected.isNonDefault,
                                    runShell = executeShellAndGetOutput,
                                    sharpPixel = expected.sharpPixel,
                                    hardMipBoundary = expected.hardMipBoundary
                                )
                                isVerifying = false
                            }
                        },
                        enabled = !isVerifying && !isExecuting,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        Text(
                            if (isVerifying) "Memeriksa…" else if (isExecuting) "Menunggu perintah selesai…" else "Periksa sekarang",
                            color = cs.onSurface,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                    verifyResult?.let { res ->
                        res.lines.forEach { line ->
                            val mark = when (line.state) {
                                VerifyState.OK -> "✔"
                                VerifyState.MISMATCH -> "✖"
                                VerifyState.UNKNOWN -> "?"
                            }
                            val color = when (line.state) {
                                VerifyState.OK -> cs.primary
                                VerifyState.MISMATCH -> cs.error
                                VerifyState.UNKNOWN -> cs.onSurfaceVariant
                            }
                            Text(
                                "$mark ${line.label}: ${line.detail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = color
                            )
                        }
                        Text(
                            when {
                                res.hasMismatch ->
                                    "Ada nilai yang tidak sesuai. Tekan Simpan lalu periksa lagi. " +
                                        "Bila tetap berbeda, ROM mungkin memblokir perintah ini."
                                res.allOk ->
                                    "Nilai terpasang di sistem. Efek visualnya tetap perlu dilihat langsung di game."
                                else ->
                                    "Sebagian nilai tidak bisa dibaca di ROM ini, jadi tidak dapat dipastikan."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }


            // Info catatan
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "• Diubah waktu lagi main? Tutup game lalu buka lagi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    "• Paling kelihatan kalau grafis game di setelan paling rendah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

        // ── Bar aksi tetap di bawah (tidak ikut ter-scroll) ──
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isWideLandscape) 8.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        sliderIndex = 0f
                        sharpPixel = false
                        hardMipBoundary = false
                        selectedScale = LightModeScale.NORMAL
                        activePreset = "Asli"
                        verifyResult = null
                        if (sessionProfile.enabled) {
                            onSessionProfileChange(sessionProfile.copy(enabled = false))
                        }
                        val resetCmds = if (canUseTexture) {
                            TextureTweakManager.buildTextureCommands(
                                packageNames = selectedPackages,
                                lodBias = 0f,
                                sharpPixel = false,
                                hardMipBoundary = false,
                                renderScale = 1.0f,
                                includeLightMode = canUseLight
                            )
                        } else if (canUseLight) {
                            TextureTweakManager.buildLightModeCommands(selectedPackages, 1.0f)
                        } else {
                            emptyList()
                        }
                        onExecuteShellCommands(resetCmds, false)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isWideLandscape) 42.dp else 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = cs.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset ke Asli", color = cs.onSurface, fontSize = 13.sp, maxLines = 1)
                }

                Button(
                    onClick = {
                        val cmds = if (!canUseTexture || selectedTab == 1) {
                            // Khusus GPU Mali / Mode Ringan: hanya jalankan downscale resolusi game
                            val scale = if (enableForTargetGame && canUseLight) selectedScale.scaleFactor else 1.0f
                            TextureTweakManager.buildLightModeCommands(selectedPackages, scale)
                        } else {
                            val effectiveLevel = if (enableForTargetGame) currentLevel else TextureLevel.ASLI
                            TextureTweakManager.buildTextureCommands(
                                packageNames = selectedPackages,
                                lodBias = effectiveLevel.lodBias,
                                sharpPixel = enableForTargetGame && sharpPixel,
                                hardMipBoundary = enableForTargetGame && hardMipBoundary,
                                renderScale = if (enableForTargetGame && canUseLight) selectedScale.scaleFactor else 1.0f,
                                includeLightMode = canUseLight
                            )
                        }
                        val forceStopCmds = TextureTweakManager.sanitizePackages(selectedPackages)
                            .map { "am force-stop $it 2>/dev/null || pkill -f $it 2>/dev/null || true" }
                        onExecuteShellCommands(cmds + forceStopCmds, true)
                        if (sessionProfile.enabled) onSessionProfileChange(buildSessionProfile(true))
                    },
                    enabled = isCurrentTabAllowed,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(if (isWideLandscape) 42.dp else 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    )
                ) {
                    Text(
                        text = if (isCurrentTabAllowed) "Simpan" else "Gunakan Mode Ringan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
        }
    
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Komponen kecil
// ─────────────────────────────────────────────────────────────
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun AppPickRow(
    app: TextureTarget,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                app.appName,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!app.isKnownGame) {
            Text(
                "Belum teruji",
                style = MaterialTheme.typography.labelSmall,
                color = cs.tertiary
            )
        }
    }
}

@Composable
private fun TargetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) cs.primary else cs.surfaceContainerHighest,
        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outline.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            color = if (selected) cs.onPrimary else cs.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun TabChip(
    modifier: Modifier = Modifier,
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val contentColor = if (selected) cs.onPrimary else cs.onSurfaceVariant
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) cs.primary else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TweakSwitchRow(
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

@Composable
private fun InteractiveBeforeAfterPreview(
    levelIndex: Int,
    sharpPixel: Boolean
) {
    var splitRatio by remember { mutableFloatStateOf(0.5f) }
    var holdOriginal by remember { mutableStateOf(false) }
    val effectiveSplit = if (holdOriginal) 1f else splitRatio

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    splitRatio = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val splitX = size.width * effectiveSplit

            val fineCell = 10f
            for (r in 0..(size.height / fineCell).toInt()) {
                for (c in 0..(splitX / fineCell).toInt()) {
                    val isBrick = r < (size.height * 0.45f) / fineCell
                    val color = if (isBrick) {
                        if ((r + c) % 2 == 0) Color(0xFF7A6855) else Color(0xFF635343)
                    } else {
                        if ((r + c) % 2 == 0) Color(0xFF4F6B3C) else Color(0xFF3E572E)
                    }
                    drawRect(color, Offset(c * fineCell, r * fineCell), Size(fineCell, fineCell))
                }
            }

            val blockSize = ((levelIndex + 1) * 9f).coerceAtLeast(10f)
            val startCol = (splitX / blockSize).toInt()
            for (r in 0..(size.height / blockSize).toInt()) {
                for (c in startCol..(size.width / blockSize).toInt()) {
                    val isBrick = r < (size.height * 0.45f) / blockSize
                    val color = if (isBrick) {
                        if ((r + c) % 2 == 0) Color(0xFF756556) else Color(0xFF5D4F42)
                    } else {
                        if ((r * 2 + c) % 2 == 0) Color(0xFF4A613B) else Color(0xFF394D2C)
                    }
                    drawRect(
                        color = color,
                        topLeft = Offset(c * blockSize, r * blockSize),
                        size = Size(blockSize, blockSize),
                        alpha = if (sharpPixel) 1f else 0.7f
                    )
                }
            }

            drawLine(Color.White, Offset(splitX, 0f), Offset(splitX, size.height), strokeWidth = 3f)
            drawCircle(Color.White, radius = 16.dp.toPx(), center = Offset(splitX, size.height / 2f))
        }

        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.55f)
        ) {
            Text("SEBELUM", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }

        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.55f)
        ) {
            Text("SESUDAH", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            holdOriginal = true
                            tryAwaitRelease()
                            holdOriginal = false
                        }
                    )
                },
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.65f)
        ) {
            Text(
                text = "Tahan: Sebelum",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
