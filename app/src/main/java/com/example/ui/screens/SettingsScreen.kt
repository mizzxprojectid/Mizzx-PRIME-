package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.license.LicenseManager
import com.example.license.LicenseResult
import com.example.license.LicenseTier
import com.example.prime.drawLogo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cloud.CloudUiState
import com.example.cloud.UserInfoProfile
import com.example.data.ExecutionBackend
import com.example.data.WirelessPreferences
import com.example.gamespace.RootAccessManager
import com.example.license.LicenseProfileCard
import com.example.stats.UserStatsCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeCard
import com.example.ui.theme.PrimeSectionTitle

@Composable
fun SettingsScreen(
    preferences: WirelessPreferences,
    scriptsCount: Int,
    logsCount: Int,
    hasOverlayPermission: Boolean,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetTerminalFontSize: (Int) -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onClearTerminal: () -> Unit,
    hasUsageStatsPermission: Boolean = false,
    keyFingerprint: String = "",
    onSetExecutionBackend: (ExecutionBackend) -> Unit = {},
    onSetAutoConnectMdns: (Boolean) -> Unit = {},
    onSetAutoRunScriptsOnConnect: (Boolean) -> Unit = {},
    onOpenWirelessDebug: () -> Unit = {},
    onOpenUsageAccessSettings: () -> Unit = {},
    onResetRsaIdentity: () -> Unit = {},
    isFirebaseSignedIn: Boolean = false,
    globalUserCountState: CloudUiState<Long> = CloudUiState.Loading,
    userProfileState: CloudUiState<UserInfoProfile?> = CloudUiState.Loading,
    onStopAllFeatures: () -> Unit = {},
    onNavigateToProducts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showClearHistoryDialog by rememberSaveable { mutableStateOf(false) }
    var showResetRsaDialog by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val licenseManager = remember(context) { LicenseManager.get(context) }
                val licenseResult by licenseManager.state.collectAsStateWithLifecycle()
                val numericId = remember(licenseManager) {
                    val b = licenseManager.deviceId
                    val raw = ((b[0].toInt() and 0xFF) shl 16) or
                        ((b[1].toInt() and 0xFF) shl 8) or
                        (b[2].toInt() and 0xFF)
                    (raw % 900000) + 100000
                }
                val openExternalUrl = remember(context) {
                    { url: String ->
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Header Logo + ID Badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Canvas(modifier = Modifier.size(32.dp)) {
                                drawLogo(c = center, r = size.minDimension * 0.44f)
                            }
                            Text(
                                text = "By mizzxproject.id",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "ID $numericId",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Hentikan Semua Fitur
                    PrimeCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Hentikan Semua Fitur",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Semua fitur dan service akan dihentikan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    onStopAllFeatures()
                                    Toast.makeText(
                                        context,
                                        "Semua fitur dan service dihentikan",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text("Berhenti", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Kartu ID & Status Paket (Free / Standard / Pro)
                    val activeTier = (licenseResult as? LicenseResult.Valid)?.info?.tier ?: LicenseTier.FREE
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable(enabled = activeTier != LicenseTier.PRO) { onNavigateToProducts() },
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "$numericId",
                                    fontSize = 28.sp,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Mizzx PRIME ${activeTier.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (activeTier) {
                                        LicenseTier.PRO -> "Lisensi Pro aktif. Semua fitur dan modul terbuka."
                                        LicenseTier.STANDARD -> "Lisensi Standard aktif. Upgrade ke Pro untuk membuka Boost & modul VVIP."
                                        LicenseTier.FREE -> "Mode Free aktif. Upgrade ke Standard atau Pro untuk fitur lengkap."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Kartu Environment
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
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
                                Text(
                                    text = "Environment",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = BuildConfig.VERSION_NAME,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Android,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Android Version",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Memory,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "ABI Supported",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = Build.SUPPORTED_ABIS.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Kartu Komunitas Resmi
                    ProfileCommunityCard(
                        icon = Icons.Filled.Campaign,
                        iconTint = Color(0xFF25D366),
                        title = "Join Saluran WhatsApp",
                        subtitle = "Bergabunglah ke saluran resmi untuk memantau update terbaru dan pengumuman resmi.",
                        onClick = { openExternalUrl("https://whatsapp.com/channel/0029VaZjYZn3wtbIU7qvdc26") }
                    )
                    ProfileCommunityCard(
                        icon = Icons.Filled.MusicNote,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "Ikuti TikTok Resmi",
                        subtitle = "Ikuti TikTok resmi kami untuk update terbaru, konten Mizzx PRIME dan pengumuman resmi.",
                        onClick = { openExternalUrl("https://www.tiktok.com/@mizzxproject.id?is_from_webapp=1&sender_device=pc") }
                    )
                    ProfileCommunityCard(
                        icon = Icons.Filled.Forum,
                        iconTint = Color(0xFF5865F2),
                        title = "Join Discord Server",
                        subtitle = "Gabung ke komunitas Discord resmi kami untuk informasi terbaru, feedback dan pengumuman resmi.",
                        onClick = { openExternalUrl("https://discord.gg/t8V8JvFbu") }
                    )
                }
            }

            // License section
            item {
                SettingsSectionHeader(title = "Lisensi")
            }

            item {
                LicenseProfileCard()
            }

            // Info pengguna & jumlah pengguna komunitas
            item {
                SettingsSectionHeader(title = "Info Pengguna")
            }

            item {
                UserStatsCard(
                    isSignedIn = isFirebaseSignedIn,
                    globalCountState = globalUserCountState,
                    userProfileState = userProfileState
                )
            }

            // Appearance & Terminal section
            item {
                SettingsSectionHeader(title = "Tampilan & Terminal")
            }

            item {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        icon = Icons.Filled.DarkMode,
                        title = "Mode Gelap",
                        subtitle = if (preferences.darkTheme) "Tema gelap Apex Emerald aktif" else "Tema terang Glacial Porcelain aktif",
                        checked = preferences.darkTheme,
                        onCheckedChange = onSetDarkTheme,
                        testTag = "settings_dark_theme_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsLeadingBadge(icon = Icons.Filled.FormatSize)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ukuran Teks Terminal",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Saat ini ${preferences.terminalFontSizeSp}sp monospace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val fontOptions = listOf(11 to "Kecil", 12 to "Standar", 14 to "Besar")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            fontOptions.forEachIndexed { index, (sizeSp, label) ->
                                SegmentedButton(
                                    selected = preferences.terminalFontSizeSp == sizeSp,
                                    onClick = { onSetTerminalFontSize(sizeSp) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = fontOptions.size
                                    ),
                                    modifier = Modifier.testTag("settings_font_${sizeSp}")
                                ) {
                                    Text("$label ($sizeSp)")
                                }
                            }
                        }
                    }
                }
            }

            // Shell connection section
            item {
                SettingsSectionHeader(title = "Koneksi Shell")
            }

            item {
                SettingsGroupCard {
                    LaunchedEffect(Unit) { RootAccessManager.init(context) }
                    val isRootActive by RootAccessManager.isActivated.collectAsStateWithLifecycle()
                    LaunchedEffect(isRootActive, preferences.executionBackend) {
                        if (preferences.executionBackend == ExecutionBackend.ROOT && !isRootActive) {
                            onSetExecutionBackend(ExecutionBackend.AUTO)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingsLeadingBadge(icon = Icons.Filled.Terminal)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Jalur Eksekusi Shell",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val activeLabel = if (preferences.executionBackend == ExecutionBackend.ROOT && !isRootActive) {
                                    "Otomatis (Root non-aktif)"
                                } else {
                                    preferences.executionBackend.label
                                }
                                Text(
                                    text = if (isRootActive) "Aktif: $activeLabel" else "Aktif: $activeLabel • Root (su) terkunci (non-root)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val backends = ExecutionBackend.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            backends.forEachIndexed { index, backend ->
                                val isOptionEnabled = backend != ExecutionBackend.ROOT || isRootActive
                                SegmentedButton(
                                    enabled = isOptionEnabled,
                                    selected = preferences.executionBackend == backend && isOptionEnabled,
                                    onClick = { if (isOptionEnabled) onSetExecutionBackend(backend) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = backends.size
                                    ),
                                    modifier = Modifier.testTag("settings_backend_${backend.name.lowercase()}")
                                ) {
                                    Text(
                                        text = when (backend) {
                                            ExecutionBackend.AUTO -> "Otomatis"
                                            ExecutionBackend.ADB_WIRELESS -> "ADB WiFi"
                                            ExecutionBackend.SHIZUKU -> "Shizuku"
                                            ExecutionBackend.ROOT -> "Root (su)"
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsSwitchRow(
                        icon = Icons.Filled.Radar,
                        title = "Auto-Connect mDNS",
                        subtitle = "Otomatis sambung ke Wireless ADB saat port terdeteksi",
                        checked = preferences.autoConnectMdns,
                        onCheckedChange = onSetAutoConnectMdns,
                        testTag = "settings_auto_connect_mdns_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsSwitchRow(
                        icon = Icons.Filled.PlayCircle,
                        title = "Auto-Run Module saat Terhubung",
                        subtitle = "Jalankan skrip bertanda auto-run begitu koneksi siap",
                        checked = preferences.autoRunScriptsOnConnect,
                        onCheckedChange = onSetAutoRunScriptsOnConnect,
                        testTag = "settings_auto_run_scripts_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.WifiTethering,
                        title = "Debug Nirkabel & Log mDNS",
                        subtitle = "Pairing kode TLS, sambung manual IP:Port & pantau log",
                        onClick = onOpenWirelessDebug,
                        testTag = "settings_open_wireless_debug_button"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = "Kelola Shizuku",
                        subtitle = "Aktifkan layanan dan kelola izin melalui aplikasi Shizuku",
                        onClick = onOpenShizukuApp,
                        testTag = "settings_open_shizuku_button"
                    )
                }
            }

            // Security & System Permissions section
            item {
                SettingsSectionHeader(title = "Keamanan & Sistem")
            }

            item {
                SettingsGroupCard {
                    SettingsActionRow(
                        icon = Icons.Filled.DeveloperMode,
                        title = "Opsi Developer",
                        subtitle = "Buka pengaturan Debug Nirkabel Android",
                        onClick = onOpenDeveloperSettings,
                        testTag = "settings_open_dev_button"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.Layers,
                        title = "Izin Overlay Sistem",
                        subtitle = if (hasOverlayPermission) "Diizinkan (FPS Overlay aktif global)"
                        else "Belum diizinkan • ketuk untuk memberi izin",
                        onClick = onOpenOverlaySettings,
                        testTag = "settings_open_overlay_button"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.QueryStats,
                        title = "Izin Akses Penggunaan (Usage Stats)",
                        subtitle = if (hasUsageStatsPermission) "Diizinkan (deteksi game otomatis aktif)"
                        else "Belum diizinkan • ketuk untuk memberi izin",
                        onClick = onOpenUsageAccessSettings,
                        testTag = "settings_open_usage_stats_button"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.DoNotDisturbOn,
                        title = "Akses Jangan Ganggu (DND)",
                        subtitle = "Kelola izin fokus notifikasi saat bermain game",
                        onClick = onOpenDndSettings,
                        testTag = "settings_open_dnd_button"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.Key,
                        title = "Reset Kunci RSA-2048 ADB",
                        subtitle = if (keyFingerprint.isNotBlank()) "Sidik jari: ${keyFingerprint.take(18)}…"
                        else "Buat ulang pasangan kunci autentikasi Wireless ADB",
                        onClick = { showResetRsaDialog = true },
                        testTag = "settings_reset_rsa_button"
                    )
                }
            }

            // Data & Storage section
            item {
                SettingsSectionHeader(title = "Data & Penyimpanan")
            }

            item {
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsLeadingBadge(icon = Icons.Filled.Extension)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Module & Skrip Tersimpan",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$scriptsCount module/skrip tersimpan di database lokal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.DeleteSweep,
                        title = "Bersihkan Riwayat Eksekusi",
                        subtitle = "$logsCount catatan eksekusi tersimpan",
                        onClick = { showClearHistoryDialog = true },
                        testTag = "settings_clear_history_button"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsActionRow(
                        icon = Icons.Filled.CleaningServices,
                        title = "Bersihkan Output Konsol Terminal",
                        subtitle = "Hapus buffer log tampilan terminal saat ini",
                        onClick = onClearTerminal,
                        testTag = "settings_clear_terminal_button"
                    )
                }
            }

            // About section
            item {
                SettingsSectionHeader(title = "Tentang Aplikasi")
            }

            item {
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsLeadingBadge(icon = Icons.Filled.Info)
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Mizzx PRIME+ v1.1",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "GAME PRIME+SHELL ADB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "id.mizzxproject.prime",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Developer: mizzxproject.id",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            icon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
            title = { Text("Hapus Semua Riwayat?") },
            text = {
                Text("Semua catatan riwayat eksekusi ($logsCount log) akan dihapus secara permanen dari perangkat.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_dialog_button")
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showResetRsaDialog) {
        AlertDialog(
            onDismissRequest = { showResetRsaDialog = false },
            icon = { Icon(Icons.Filled.Restore, contentDescription = null) },
            title = { Text("Reset Kunci RSA ADB?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pasangan kunci RSA-2048 baru akan dibuat. Anda perlu melakukan pairing ulang Wireless Debugging setelah reset.")
                    if (keyFingerprint.isNotBlank()) {
                        Text(
                            text = keyFingerprint,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetRsaDialog = false
                        onResetRsaIdentity()
                    },
                    modifier = Modifier.testTag("confirm_reset_rsa_dialog_button")
                ) {
                    Text("Reset Kunci", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetRsaDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    PrimeSectionTitle(title = title)
}

@Composable
private fun SettingsGroupCard(
    content: @Composable () -> Unit
) {
    PrimeCard(
        accent = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
private fun SettingsLeadingBadge(icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            SettingsLeadingBadge(icon = icon)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            SettingsLeadingBadge(icon = icon)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileCommunityCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    PrimeCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
