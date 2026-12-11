package com.example.gamespace

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.data.WirelessPreferences
import com.example.license.LicenseConfig
import com.example.license.LicenseManager
import com.example.license.LicenseResult
import com.example.license.LicenseTier
import com.example.ffsensi.model.FreeFireApp
import com.example.ffsensi.model.FreeFirePackages
import com.example.ffsensi.model.SensiProfilePreset
import com.example.ffsensi.model.SensitivityRecommendation
import com.example.optimizer.GamingDnsPreset
import com.example.optimizer.TouchBoostConfig
import com.example.smartdpi.SmartSwitchProfile
import com.example.tweak.TextureSessionProfile
import com.example.tweak.TextureTarget
import com.example.tweak.NonRootGamingProfile
import com.example.tweak.RootGamingProfile
import com.example.tweak.TextureTweakManager
import com.example.ui.components.BackgroundAppFreezerSection
import com.example.ui.components.FreeFireSensiSection
import com.example.ui.components.NetworkDnsStabilizerSection
import com.example.ui.components.SensitivityXySection
import com.example.ui.components.SmartSwitchDpiSection
import com.example.ui.components.ThermalGuardSection
import com.example.ui.components.TouchBoostSection
import com.example.ui.screens.TextureFeatureMenuCard
import com.example.ui.screens.NonRootFeatureMenuCard
import com.example.ui.screens.NonRootGamingScreen
import com.example.ui.screens.RootFeatureMenuCard
import com.example.ui.screens.RootGamingScreen
import com.example.ui.screens.TextureTweakScreen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ShellPackageLoader
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldOn
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PrimeCard
import com.example.ui.theme.PrimeGold
import com.example.ui.theme.PrimeOutline
import com.example.ui.theme.PrimeOutlineSoft
import com.example.ui.theme.PrimeSectionTitle
import com.example.ui.theme.PrimeSurfaceHigh
import com.example.ui.theme.PrimeSurfaceLow
import com.example.ui.theme.PrimeSurfaceMid
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val CROSSHAIR_COLORS = mapOf(
    "#00FF88" to Color(0xFF00FF88),
    "#FF3B30" to Color(0xFFFF3B30),
    "#00E5FF" to Color(0xFF00E5FF),
    "#FFD60A" to Color(0xFFFFD60A),
    "#FFFFFF" to Color(0xFFFFFFFF),
    "#D946EF" to Color(0xFFD946EF)
)

private fun syncCrosshairAndNotify(ctx: Context, cfg: CrosshairConfig) {
    PrimeStore.saveCrosshairConfig(ctx, cfg)
    if (OverlayService.isRunning) {
        runCatching {
            ctx.startService(
                Intent(ctx, OverlayService::class.java).setAction(OverlayService.ACTION_REFRESH_CROSSHAIR)
            )
        }
    }
}

@Composable
fun GameTabContent(
    games: List<GameItem>?,
    telemetry: GameHardwareTelemetry?,
    gameProfiles: Map<String, String>,
    globalProfile: String,
    pins: Set<String>,
    customGames: Set<String> = emptySet(),
    lastPlayed: GameItem?,
    onTogglePin: (String) -> Unit,
    onToggleCustomGame: (String) -> Unit = {},
    onQuickPlay: (GameItem) -> Unit,
    onSelectGame: (GameItem) -> Unit
) {
    var showAddGameDialog by remember { mutableStateOf(false) }

    if (showAddGameDialog) {
        AddManualGameDialog(
            customGames = customGames,
            onToggleCustomGame = onToggleCustomGame,
            onDismiss = { showAddGameDialog = false }
        )
    }
    val tempC = telemetry?.batteryTempC ?: 0f
    val tempAccent = when {
        tempC >= 42f -> ErrorDark
        tempC >= 38f -> NeonAmber
        else -> NeonCyan
    }
    val battPct = telemetry?.batteryPercent ?: 100
    val battAccent = if (battPct <= 20) ErrorDark else if (battPct <= 40) NeonAmber else ApexEmerald

    LazyVerticalGrid(
        columns = GridCells.Adaptive(236.dp),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimeStatTile(
                    value = "${games?.size ?: 0}",
                    label = "Game",
                    icon = Icons.Filled.SportsEsports,
                    accent = ApexEmerald,
                    modifier = Modifier.weight(1f)
                )
                PrimeStatTile(
                    value = telemetry?.let { "%.1f GB".format(it.availableRamMb / 1024f) } ?: "—",
                    label = "RAM bebas",
                    icon = Icons.Filled.Memory,
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                PrimeStatTile(
                    value = telemetry?.let { "${it.batteryPercent}%" } ?: "—",
                    label = "Baterai",
                    icon = Icons.Filled.BatteryChargingFull,
                    accent = battAccent,
                    modifier = Modifier.weight(1f)
                )
                PrimeStatTile(
                    value = telemetry?.let { "%.1f°C".format(it.batteryTempC) } ?: "—",
                    label = "Suhu",
                    icon = Icons.Filled.Thermostat,
                    accent = tempAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        lastPlayed?.let { lp ->
            val lpProfile = gameProfiles[lp.pkg] ?: globalProfile
            item(span = { GridItemSpan(maxLineSpan) }) {
                PrimeCard(
                    accent = ApexEmerald,
                    shape = RoundedCornerShape(18.dp),
                    showSubtleGrid = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GameIcon(lp, 52.dp, accent = ApexEmerald)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "TERAKHIR DIMAINKAN",
                                    fontFamily = MonoFontFamily,
                                    color = ApexEmerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp
                                )
                                ProfileChip(lpProfile)
                            }
                            Text(
                                text = lp.name,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextPrimaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onQuickPlay(lp) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexEmerald,
                                contentColor = ApexEmeraldOn
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("game_prime_quick_play_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Lanjutkan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) { LiveMonitorCard() }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimeSectionTitle(title = "Pustaka Game", accent = ApexEmerald)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!games.isNullOrEmpty()) {
                        Text(
                            text = "${games.size} game • ${pins.count { p -> games.any { it.pkg == p } }} pin",
                            fontFamily = MonoFontFamily,
                            color = TextSecondaryDark,
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ApexEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.clickable { showAddGameDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah Game Manual",
                                tint = ApexEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Tambah Game",
                                color = ApexEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        when {
            games == null -> item(span = { GridItemSpan(maxLineSpan) }) {
                PrimeCard(accent = NeonCyan, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = ApexEmerald,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Memindai game terpasang…", color = TextSecondaryDark, fontSize = 13.sp)
                    }
                }
            }
            games.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                PrimeCard(
                    accent = NeonCyan,
                    shape = RoundedCornerShape(16.dp),
                    showSubtleGrid = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ApexEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.35f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SportsEsports,
                                    contentDescription = null,
                                    tint = ApexEmerald,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = "Belum ada game terdeteksi",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryDark,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Hanya aplikasi game yang ditampilkan di sini. Pasang game atau tambahkan aplikasi secara manual.",
                            color = TextSecondaryDark,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showAddGameDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexEmerald,
                                contentColor = ApexEmeraldOn
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah Game Manual", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
            else -> items(
                games.sortedWith(compareByDescending<GameItem> { it.pkg in pins }.thenBy { it.name.lowercase() }),
                key = { it.pkg }
            ) { game ->
                GameCard(
                    game = game,
                    profile = gameProfiles[game.pkg] ?: globalProfile,
                    pinned = game.pkg in pins,
                    onPin = { onTogglePin(game.pkg) },
                    onClick = { onSelectGame(game) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeTabContent(
    globalProfile: String,
    onProfileChange: (String) -> Unit,
    toggles: List<Boolean>,
    onToggleChange: (Int, Boolean) -> Unit
) {
    val ctx = LocalContext.current
    var whitelist by remember { mutableStateOf(PrimeStore.ramWhitelist(ctx)) }
    var showWhitelistSheet by remember { mutableStateOf(false) }

    val toggleMeta = remember {
        listOf(
            Icons.Filled.NotificationsOff to NeonCyan,
            Icons.Filled.CleaningServices to ApexEmerald,
            Icons.Filled.Brightness6 to NeonAmber,
            Icons.Filled.PhoneDisabled to ErrorDark,
            Icons.Filled.Speed to ApexEmerald,
            Icons.Filled.Layers to NeonCyan
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            PrimeCard(
                accent = primeProfileAccent(globalProfile),
                shape = RoundedCornerShape(16.dp),
                showSubtleGrid = true,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = primeProfileAccent(globalProfile),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Profil performa bawaan",
                                fontFamily = DisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryDark
                            )
                        }
                        ProfileChip(globalProfile, showIcon = true)
                    }
                    ProfilePicker(globalProfile, onProfileChange)
                    Text(
                        text = PROFILES[globalProfile] ?: "",
                        color = TextSecondaryDark,
                        fontSize = 12.sp
                    )
                }
            }
        }

        item {
            PrimeCard(
                accent = NeonCyan,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Otomatisasi saat game dibuka",
                        fontFamily = DisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    TOGGLES.forEachIndexed { idx, label ->
                        val (icon, tint) = toggleMeta.getOrElse(idx) { Icons.Filled.Tune to ApexEmerald }
                        ConfigSwitch(
                            label = label,
                            checked = toggles[idx],
                            onChange = { onToggleChange(idx, it) },
                            icon = icon,
                            iconTint = tint
                        )
                        if (idx < TOGGLES.size - 1) {
                            HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        item {
            PrimeCard(
                accent = PrimeGold,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimeGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, PrimeGold.copy(alpha = 0.35f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = PrimeGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                                text = "Whitelist RAM Boost",
                                fontFamily = DisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryDark
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PrimeGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${whitelist.size}",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = PrimeGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = if (whitelist.isEmpty()) {
                                "Belum ada pengecualian. WhatsApp/Discord bisa ikut dihentikan saat RAM Boost."
                            } else {
                                "${whitelist.size} aplikasi dilindungi agar tetap aktif saat RAM Boost."
                            },
                            color = TextSecondaryDark,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = { showWhitelistSheet = true },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimeGold),
                        border = BorderStroke(1.dp, PrimeGold.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("game_prime_whitelist_button")
                    ) {
                        Text("Atur", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showWhitelistSheet) {
        var installedApps by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
        LaunchedEffect(showWhitelistSheet) {
            installedApps = withContext(Dispatchers.IO) {
                val pm = ctx.packageManager
                pm.getInstalledApplications(0)
                    .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != ctx.packageName }
                    .map {
                        it.packageName to (runCatching { pm.getApplicationLabel(it).toString() }.getOrDefault(it.packageName))
                    }
                    .sortedBy { it.second.lowercase() }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showWhitelistSheet = false },
            containerColor = PrimeSurfaceMid,
            contentColor = TextPrimaryDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Whitelist RAM Boost",
                    fontFamily = DisplayFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Text(
                    text = "Centang aplikasi yang tidak boleh dihentikan saat RAM Boost.",
                    color = TextSecondaryDark,
                    fontSize = 12.sp
                )
                val list = installedApps
                if (list == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = ApexEmerald, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Memuat daftar aplikasi…", color = TextSecondaryDark, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(list, key = { it.first }) { (pkg, label) ->
                            val checked = whitelist.contains(pkg)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        whitelist = PrimeStore.setRamWhitelisted(ctx, pkg, !checked)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        whitelist = PrimeStore.setRamWhitelisted(ctx, pkg, it)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ApexEmerald,
                                        checkmarkColor = ApexEmeraldOn,
                                        uncheckedColor = PrimeOutline
                                    )
                                )
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .padding(start = 8.dp)
                                ) {
                                    Text(label, color = TextPrimaryDark, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(pkg, fontFamily = MonoFontFamily, color = TextSecondaryDark, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { showWhitelistSheet = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexEmerald,
                        contentColor = ApexEmeraldOn
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Selesai", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun TweakTabContent(
    games: List<GameItem>?,
    lastPlayed: GameItem?
) {
    val ctx = LocalContext.current
    val gameList = games.orEmpty()
    var selectedPkg by remember(gameList.size, lastPlayed?.pkg) {
        mutableStateOf(lastPlayed?.pkg ?: gameList.firstOrNull()?.pkg ?: "")
    }
    val activeGame = gameList.firstOrNull { it.pkg == selectedPkg } ?: gameList.firstOrNull()
    val pkg = activeGame?.pkg.orEmpty()

    var animScale by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.animScale(ctx, pkg) else "1.0") }
    var hz by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.refreshRate(ctx, pkg) else "default") }
    var dpiDp by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.dpiScale(ctx, pkg) else "default") }
    var customDpiInput by remember(pkg) { mutableStateOf(if (dpiDp != "default") dpiDp else "") }
    var bright by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.brightnessPercent(ctx, pkg) else -1) }
    var dns by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.dnsPreset(ctx, pkg) else "default") }
    var keepScreenOn by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.keepScreenOn(ctx, pkg) else false) }
    var smoothUi by remember(pkg) { mutableStateOf(if (pkg.isNotEmpty()) PrimeStore.smoothUi(ctx, pkg) else false) }
    var crosshair by remember { mutableStateOf(PrimeStore.loadCrosshairConfig(ctx)) }
    val licenseState by remember(ctx) { LicenseManager.get(ctx) }.state.collectAsState()
    val activeTier = (licenseState as? LicenseResult.Valid)?.info?.tier
    val hasStandard = activeTier != null && activeTier.code >= LicenseTier.STANDARD.code

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            PrimeCard(
                accent = ApexEmerald,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = ApexEmerald, modifier = Modifier.size(18.dp))
                        Text("Target Game", fontFamily = DisplayFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                    }
                    if (gameList.isEmpty()) {
                        Text("Belum ada game terdeteksi. Pasang game lalu segarkan di tab Game.", color = TextSecondaryDark, fontSize = 12.sp)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(gameList, key = { it.pkg }) { g ->
                                val sel = g.pkg == pkg
                                Button(
                                    onClick = { selectedPkg = g.pkg },
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (sel) ApexEmerald else PrimeSurfaceLow,
                                        contentColor = if (sel) ApexEmeraldOn else TextPrimaryDark
                                    ),
                                    border = BorderStroke(1.dp, if (sel) ApexEmerald else PrimeOutline.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                ) {
                                    Text(g.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        Text(
                            text = "Pengaturan diterapkan otomatis ke ${activeGame?.name ?: "game"} saat Overlay & Shizuku aktif.",
                            color = TextSecondaryDark,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        if (pkg.isNotEmpty()) {
            item {
                PrimeCard(
                    accent = NeonCyan,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.TouchApp, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Text("Layar & Sentuhan", fontFamily = DisplayFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                        }

                        Text("Skala animasi", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimaryDark)
                        OptionChipRow(
                            options = listOf("0.0" to "0x (Mati)", "0.5" to "0.5x", "0.75" to "0.75x", "1.0" to "1x"),
                            selected = animScale,
                            onSelect = { animScale = it; PrimeStore.setAnimScale(ctx, pkg, it) }
                        )

                        HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                        Text("Refresh rate layar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimaryDark)
                        OptionChipRow(
                            options = listOf("default" to "Default", "60" to "60Hz", "90" to "90Hz", "120" to "120Hz"),
                            selected = hz,
                            onSelect = { hz = it; PrimeStore.setRefreshRate(ctx, pkg, it) },
                            accent = NeonCyan,
                            onAccent = Color(0xFF002436)
                        )

                        HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                        ConfigSwitch(
                            label = "Smooth UI",
                            subtitle = "Refresh rate tertinggi + kurangi blur sistem saat game dibuka. Dipulihkan otomatis saat keluar.",
                            checked = smoothUi,
                            onChange = {
                                smoothUi = it
                                PrimeStore.setSmoothUi(ctx, pkg, it)
                            },
                            icon = Icons.Filled.Speed,
                            iconTint = ApexEmerald
                        )

                        HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DPI Licin (Smallest Width)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimaryDark)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ApexEmerald.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (dpiDp == "default") "DEFAULT" else "${dpiDp}DP",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ApexEmerald,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        OptionChipRow(
                            options = listOf("default" to "Default", "500" to "500dp", "600" to "600dp", "720" to "720dp"),
                            selected = dpiDp,
                            onSelect = {
                                dpiDp = it
                                customDpiInput = if (it == "default") "" else it
                                PrimeStore.setDpiScale(ctx, pkg, it)
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customDpiInput,
                                onValueChange = { txt -> customDpiInput = txt.filter { it.isDigit() }.take(4) },
                                placeholder = { Text("Custom dp (320–1200)", fontSize = 12.sp, color = TextSecondaryDark) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(11.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ApexEmerald,
                                    unfocusedBorderColor = PrimeOutline,
                                    focusedTextColor = TextPrimaryDark,
                                    unfocusedTextColor = TextPrimaryDark,
                                    cursorColor = ApexEmerald,
                                    focusedContainerColor = PrimeSurfaceLow,
                                    unfocusedContainerColor = PrimeSurfaceLow
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val v = customDpiInput.toIntOrNull()
                                    if (v != null && v in 320..1200) {
                                        dpiDp = v.toString()
                                        PrimeStore.setDpiScale(ctx, pkg, dpiDp)
                                        Toast.makeText(ctx, "DPI custom ${dpiDp}dp disimpan", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(ctx, "Masukkan angka 320 sampai 1200", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ApexEmerald,
                                    contentColor = ApexEmeraldOn
                                ),
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text("Simpan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Text(
                            text = "Membuat aim lebih responsif tanpa menurunkan grafik (otomatis reset saat keluar Overlay).",
                            color = TextSecondaryDark,
                            fontSize = 11.sp
                        )

                        HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                        Text("Kunci kecerahan layar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimaryDark)
                        OptionChipRow(
                            options = listOf("-1" to "Default", "50" to "50%", "75" to "75%", "100" to "100%"),
                            selected = bright.toString(),
                            onSelect = {
                                val v = it.toIntOrNull() ?: -1
                                bright = v
                                PrimeStore.setBrightnessPercent(ctx, pkg, v)
                            },
                            accent = NeonAmber,
                            onAccent = Color(0xFF2B1900)
                        )

                        HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                        ConfigSwitch(
                            label = "Anti-Redup Layar (Keep Screen On)",
                            subtitle = "Layar tetap menyala selama berada di lobi atau pertandingan.",
                            checked = keepScreenOn,
                            onChange = {
                                keepScreenOn = it
                                PrimeStore.setKeepScreenOn(ctx, pkg, it)
                            },
                            icon = Icons.Filled.Visibility,
                            iconTint = NeonAmber
                        )
                    }
                }
            }
        }

        item {
            PrimeCard(
                accent = PrimeGold,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = PrimeGold, modifier = Modifier.size(18.dp))
                        Text("Jaringan & Bidikan", fontFamily = DisplayFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                    }

                    if (pkg.isNotEmpty()) {
                        Text("Private DNS Gaming", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimaryDark)
                        OptionChipRow(
                            options = listOf("default" to "Default", "cloudflare" to "1.1.1.1", "google" to "Google"),
                            selected = dns,
                            onSelect = { dns = it; PrimeStore.setDnsPreset(ctx, pkg, it) },
                            accent = NeonCyan,
                            onAccent = Color(0xFF002436)
                        )
                        HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    }

                    ConfigSwitch(
                        label = "Crosshair Overlay Custom",
                        subtitle = "Titik bidik presisi di atas layar game dengan bentuk, ukuran, warna & offset.",
                        checked = crosshair.enabled,
                        onChange = {
                            crosshair = crosshair.copy(enabled = it)
                            syncCrosshairAndNotify(ctx, crosshair)
                        },
                        icon = Icons.Filled.CenterFocusStrong,
                        iconTint = ApexEmerald
                    )
                    if (crosshair.enabled) {
                        CrosshairLivePreviewBox(config = crosshair)

                        Text(
                            "Bentuk Reticle",
                            color = TextSecondaryDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OptionChipRow(
                            options = if (hasStandard) {
                                listOf("0" to "Titik", "1" to "Plus (+)", "2" to "Lingkar", "3" to "Silang (✕)", "4" to "T-Aim")
                            } else {
                                listOf("0" to "Titik", "1" to "Plus (+)")
                            },
                            selected = crosshair.style.toString(),
                            onSelect = {
                                crosshair = crosshair.copy(style = it.toIntOrNull() ?: 1)
                                syncCrosshairAndNotify(ctx, crosshair)
                            }
                        )
                        if (!hasStandard) {
                            Text(
                                "Mode Free hanya mendukung Titik & Plus (+). Upgrade ke Key Standard/Pro untuk Lingkar, Silang, T-Aim, ukuran, warna lengkap & offset.",
                                color = NeonAmber,
                                fontSize = 11.sp
                            )
                        }

                        Text(
                            "Warna Reticle",
                            color = TextSecondaryDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OptionChipRow(
                            options = listOf(
                                "#00FF88" to "Hijau",
                                "#FF3B30" to "Merah",
                                "#00E5FF" to "Cyan",
                                "#FFD60A" to "Kuning",
                                "#FFFFFF" to "Putih",
                                "#D946EF" to "Ungu"
                            ),
                            selected = crosshair.colorHex,
                            onSelect = {
                                crosshair = crosshair.copy(colorHex = it)
                                syncCrosshairAndNotify(ctx, crosshair)
                            },
                            colorDots = CROSSHAIR_COLORS
                        )

                        if (hasStandard) {
                            CrosshairSliderRow(
                                label = "Ukuran",
                                valueText = "${crosshair.sizeDp} dp",
                                value = crosshair.sizeDp.toFloat(),
                                range = 10f..36f,
                                onChange = {
                                    crosshair = crosshair.copy(sizeDp = it.roundToInt().coerceIn(10, 36))
                                    syncCrosshairAndNotify(ctx, crosshair)
                                }
                            )
                            CrosshairSliderRow(
                                label = "Ketebalan Garis",
                                valueText = "${crosshair.thicknessDp} dp",
                                value = crosshair.thicknessDp.toFloat(),
                                range = 1f..4f,
                                onChange = {
                                    crosshair = crosshair.copy(thicknessDp = it.roundToInt().coerceIn(1, 4))
                                    syncCrosshairAndNotify(ctx, crosshair)
                                }
                            )
                            CrosshairSliderRow(
                                label = "Celah Tengah",
                                valueText = "${crosshair.gapDp} dp",
                                value = crosshair.gapDp.toFloat(),
                                range = 0f..8f,
                                onChange = {
                                    crosshair = crosshair.copy(gapDp = it.roundToInt().coerceIn(0, 8))
                                    syncCrosshairAndNotify(ctx, crosshair)
                                }
                            )
                            CrosshairSliderRow(
                                label = "Opasitas",
                                valueText = "${crosshair.opacityPct}%",
                                value = crosshair.opacityPct.toFloat(),
                                range = 35f..100f,
                                onChange = {
                                    crosshair = crosshair.copy(opacityPct = it.roundToInt().coerceIn(35, 100))
                                    syncCrosshairAndNotify(ctx, crosshair)
                                }
                            )

                            ConfigSwitch(
                                label = "Outline Kontras",
                                subtitle = "Garis tepi gelap agar reticle tetap jelas di map terang.",
                                checked = crosshair.outlineEnabled,
                                onChange = {
                                    crosshair = crosshair.copy(outlineEnabled = it)
                                    syncCrosshairAndNotify(ctx, crosshair)
                                },
                                icon = Icons.Filled.Visibility,
                                iconTint = NeonCyan
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Offset Posisi: X ${crosshair.offsetX}px • Y ${crosshair.offsetY}px",
                                    color = TextSecondaryDark,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = {
                                        crosshair = crosshair.copy(offsetX = 0, offsetY = 0)
                                        syncCrosshairAndNotify(ctx, crosshair)
                                    }
                                ) {
                                    Text("Reset (0,0)", color = ApexEmerald, fontSize = 11.sp)
                                }
                            }
                            CrosshairSliderRow(
                                label = "Geser X",
                                valueText = "${crosshair.offsetX} px",
                                value = crosshair.offsetX.toFloat(),
                                range = -24f..24f,
                                onChange = {
                                    crosshair = crosshair.copy(offsetX = it.roundToInt().coerceIn(-24, 24))
                                    syncCrosshairAndNotify(ctx, crosshair)
                                }
                            )
                            CrosshairSliderRow(
                                label = "Geser Y",
                                valueText = "${crosshair.offsetY} px",
                                value = crosshair.offsetY.toFloat(),
                                range = -24f..24f,
                                onChange = {
                                    crosshair = crosshair.copy(offsetY = it.roundToInt().coerceIn(-24, 24))
                                    syncCrosshairAndNotify(ctx, crosshair)
                                }
                            )
                        }
                    }
                }
            }
        }

    }
}

@Composable
fun ProToolsTabContent(
    games: List<GameItem>?,
    lastPlayed: GameItem?,
    gameTelemetry: GameHardwareTelemetry = GameHardwareTelemetry(),
    installedApps: List<InstalledGameApp> = emptyList(),
    isBoostingRam: Boolean = false,
    preferences: WirelessPreferences = WirelessPreferences(),
    isBridgeReady: Boolean = false,
    onBoostGameRam: () -> Unit = {},
    onExecuteShellCommands: (commands: List<String>, restartGame: Boolean) -> Unit = { _, _ -> },
    onRunSingleShellCommand: suspend (String) -> String = { "" },
    onSmartSwitchProfileChange: (SmartSwitchProfile) -> Unit = {},
    onTouchBoostConfigChange: (TouchBoostConfig) -> Unit = {},
    onFrozenPackagesChange: (Set<String>) -> Unit = {},
    onGamingDnsPresetChange: (GamingDnsPreset) -> Unit = {},
    isExecuting: Boolean = false,
    onTextureSessionChange: (TextureSessionProfile) -> Unit = {},
    ffInstalledGames: List<FreeFireApp> = emptyList(),
    sensiPreset: SensiProfilePreset = SensiProfilePreset.SEIMBANG,
    sensiTargetPackage: String = FreeFirePackages.FREE_FIRE,
    isSensiExecuting: Boolean = false,
    sensiProgressText: String? = null,
    latestSensiRecommendation: SensitivityRecommendation? = null,
    onRefreshFreeFireGames: () -> Unit = {},
    onSelectSensiPreset: (SensiProfilePreset) -> Unit = {},
    onSelectSensiTargetPackage: (String) -> Unit = {},
    onSaveSensiRecommendation: (SensitivityRecommendation) -> Unit = {},
    onApplyFreeFireSensi: () -> Unit = {},
    onRestoreFreeFireSensi: () -> Unit = {},
    onCleanFreeFireCache: () -> Unit = {},
    onOpenTextureMenu: (() -> Unit)? = null,
    onRootGamingChange: (RootGamingProfile) -> Unit = {},
    onOpenRootMenu: (() -> Unit)? = null,
    onNonRootGamingChange: (NonRootGamingProfile) -> Unit = {},
    onOpenNonRootMenu: (() -> Unit)? = null
) {
    var showTextureMenu by rememberSaveable { mutableStateOf(false) }
    var showRootMenu by rememberSaveable { mutableStateOf(false) }
    var showNonRootMenu by rememberSaveable { mutableStateOf(false) }
    val selfPackage = LocalContext.current.packageName
    val activeGame = games.orEmpty().firstOrNull { it.pkg == lastPlayed?.pkg } ?: games.orEmpty().firstOrNull()

    if (showNonRootMenu) {
        BackHandler { showNonRootMenu = false }
        NonRootGamingScreen(
            profile = preferences.nonRootGaming,
            targetGameName = activeGame?.name ?: "Game Target",
            targetPackageName = activeGame?.pkg ?: "com.mobile.legends",
            availableApps = installedApps
                .filter { it.packageName != selfPackage }
                .map {
                    TextureTarget(
                        packageName = it.packageName,
                        appName = it.appName,
                        isKnownGame = it.isDetectedGame ||
                            it.packageName in TextureTweakManager.FREE_FIRE_PACKAGES
                    )
                },
            isBridgeReady = isBridgeReady,
            isExecuting = isExecuting,
            onProfileChange = onNonRootGamingChange,
            onRunShellScript = { script ->
                if (script.isNotBlank()) onExecuteShellCommands(listOf(script), false)
            },
            onBack = { showNonRootMenu = false }
        )
        return
    }
    if (showRootMenu) {
        BackHandler { showRootMenu = false }
        RootGamingScreen(
            profile = preferences.rootGaming,
            onProfileChange = onRootGamingChange,
            onBack = { showRootMenu = false },
            onRestoreNow = { script ->
                if (script.isNotBlank()) onExecuteShellCommands(listOf(script), false)
            }
        )
        return
    }
    if (showTextureMenu) {
        BackHandler { showTextureMenu = false }
        TextureTweakScreen(
            targetGameName = activeGame?.name ?: "Game Target",
            targetPackageName = activeGame?.pkg ?: "com.mobile.legends",
            // Semua aplikasi terpasang bisa dipilih; yang bukan game dikenal diberi label "Belum teruji".
            availableTargets = installedApps
                .filter { it.packageName != selfPackage }
                .map {
                    TextureTarget(
                        packageName = it.packageName,
                        appName = it.appName,
                        isKnownGame = it.isDetectedGame ||
                            it.packageName in TextureTweakManager.FREE_FIRE_PACKAGES
                    )
                },
            sessionProfile = preferences.textureSession,
            onSessionProfileChange = onTextureSessionChange,
            isBridgeReady = isBridgeReady,
            isExecuting = isExecuting,
            onBack = { showTextureMenu = false },
            // Layar tetap terbuka setelah Simpan agar hasilnya bisa langsung diperiksa.
            onExecuteShellCommands = { commands, restartGame ->
                onExecuteShellCommands(commands, restartGame)
            },
            executeShellAndGetOutput = onRunSingleShellCommand
        )
        return
    }

    val proToolsCtx = LocalContext.current
    val licenseState by remember(proToolsCtx) { LicenseManager.get(proToolsCtx) }.state.collectAsState()
    val activeTier = (licenseState as? LicenseResult.Valid)?.info?.tier
    val hasStandard = activeTier != null && activeTier.code >= LicenseTier.STANDARD.code
    val hasPro = activeTier != null && activeTier.code >= LicenseTier.PRO.code
    val openOrderWa = {
        runCatching {
            proToolsCtx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(LicenseConfig.ORDER_WHATSAPP_URL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Unit
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // FREE: Sensitivitas X + Y & Thermal Guard
        item(key = "gp_sensitivity_xy") {
            SensitivityXySection(
                isShellConnected = isBridgeReady,
                onExecuteShellCommands = onExecuteShellCommands
            )
        }
        item(key = "gp_thermal_guard") {
            ThermalGuardSection(
                telemetry = gameTelemetry,
                isBoostingRam = isBoostingRam,
                onBoostRam = onBoostGameRam
            )
        }

        // STANDARD + PRO: Tekstur & Mode Ringan, Smart Switch DPI
        item(key = "gp_texture_tweak") {
            if (hasStandard) {
                TextureFeatureMenuCard(
                    activeStatus = if (isBridgeReady) "Siap Digunakan" else "Shell Offline",
                    onClick = {
                        if (onOpenTextureMenu != null) onOpenTextureMenu()
                        else showTextureMenu = true
                    }
                )
            } else {
                TierLockedFeatureCard(
                    title = "Tekstur & Mode Ringan",
                    subtitle = "Kurangi beban tekstur & optimasi visual ringan per game.",
                    requiredTier = "STANDARD",
                    onUpgrade = openOrderWa
                )
            }
        }
        item(key = "gp_non_root_gaming") {
            NonRootFeatureMenuCard(
                profile = preferences.nonRootGaming,
                isBridgeReady = isBridgeReady,
                onClick = {
                    if (onOpenNonRootMenu != null) onOpenNonRootMenu()
                    else showNonRootMenu = true
                }
            )
        }
        item(key = "gp_root_gaming") {
            val isRootActive by RootAccessManager.isActivated.collectAsState()
            RootFeatureMenuCard(
                profile = preferences.rootGaming,
                isRootActive = isRootActive,
                onClick = {
                    if (onOpenRootMenu != null) onOpenRootMenu()
                    else showRootMenu = true
                }
            )
        }
        item(key = "gp_smart_switch_dpi") {
            if (hasStandard) {
                SmartSwitchDpiSection(
                    targetGameName = if (preferences.pinnedGamePackages.isEmpty()) {
                        "Free Fire & FF MAX"
                    } else {
                        "Otomatis: ${preferences.pinnedGamePackages.size} game pin"
                    },
                    isShellConnected = isBridgeReady,
                    profile = preferences.smartSwitch,
                    onProfileChange = onSmartSwitchProfileChange,
                    onApplyManual = { cmd -> onExecuteShellCommands(listOf(cmd), false) },
                    onResetDefault = { cmd -> onExecuteShellCommands(listOf(cmd), false) }
                )
            } else {
                TierLockedFeatureCard(
                    title = "Smart Switch DPI",
                    subtitle = "Ganti DPI otomatis saat game dibuka & reset saat keluar.",
                    requiredTier = "STANDARD",
                    onUpgrade = openOrderWa
                )
            }
        }

        // PRO ONLY: Touch Boost Pro, DNS Stabilizer, Background App Freezer
        item(key = "gp_touch_boost") {
            if (hasPro) {
                TouchBoostSection(
                    isShellConnected = isBridgeReady,
                    config = preferences.touchBoost,
                    onConfigChange = onTouchBoostConfigChange,
                    onExecuteShell = { cmd -> onExecuteShellCommands(listOf(cmd), false) }
                )
            } else {
                TierLockedFeatureCard(
                    title = "Touch Boost Pro",
                    subtitle = "Tuning respons layar sentuh ultra-cepat & anti-delay.",
                    requiredTier = "PRO",
                    onUpgrade = openOrderWa
                )
            }
        }
        item(key = "gp_dns_stabilizer") {
            if (hasPro) {
                NetworkDnsStabilizerSection(
                    isShellConnected = isBridgeReady,
                    selectedPreset = preferences.gamingDnsPreset,
                    onPresetChange = onGamingDnsPresetChange,
                    onExecuteShell = { cmd -> onExecuteShellCommands(listOf(cmd), false) }
                )
            } else {
                TierLockedFeatureCard(
                    title = "Network DNS Stabilizer",
                    subtitle = "Kunci Private DNS gaming (Cloudflare, Google, AdGuard).",
                    requiredTier = "PRO",
                    onUpgrade = openOrderWa
                )
            }
        }
        item(key = "gp_app_freezer") {
            if (hasPro) {
                BackgroundAppFreezerSection(
                    isShellConnected = isBridgeReady,
                    frozenPackages = preferences.frozenPackages,
                    installedApps = installedApps,
                    onFrozenPackagesChange = onFrozenPackagesChange,
                    onExecuteShell = { cmd -> onExecuteShellCommands(listOf(cmd), false) }
                )
            } else {
                TierLockedFeatureCard(
                    title = "Background App Freezer",
                    subtitle = "Bekukan aplikasi latar belakang agar RAM & CPU fokus ke game.",
                    requiredTier = "PRO",
                    onUpgrade = openOrderWa
                )
            }
        }
        item(key = "gp_touch_tester") {
            TouchSamplingTesterCard(
                isBridgeReady = isBridgeReady,
                onApplyRecommended = { pointerSpeed, longPressMs ->
                    onExecuteShellCommands(
                        listOf(
                            "settings put system pointer_speed $pointerSpeed",
                            "settings put secure long_press_timeout $longPressMs"
                        ),
                        false
                    )
                }
            )
        }
    }
}

@Composable
fun HistoryTabContent(sessions: List<SessionRecord>, onClearHistory: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        val latestCompleted = sessions.firstOrNull { it.durationSec > 0 }
        if (latestCompleted != null) {
            item { ShareableRecapCard(latestCompleted) }
        }
        item { WeeklyStatsRow(PrimeStore.weeklyStats(sessions)) }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimeSectionTitle(title = "Riwayat Sesi", accent = NeonCyan)
                if (sessions.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        colors = ButtonDefaults.textButtonColors(contentColor = ErrorDark)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus riwayat", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                PrimeCard(
                    accent = NeonCyan,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NeonCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
                            }
                        }
                        Text("Belum ada sesi tercatat", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimaryDark, fontSize = 14.sp)
                        Text(
                            text = "Buka game dari tab Game dengan “Main sekarang”, maka durasi, FPS rata-rata, dan suhu puncak akan tercatat otomatis di sini.",
                            color = TextSecondaryDark,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(sessions) { s ->
                val dateStr = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(s.timestamp))
                val pAccent = primeProfileAccent(s.profile)
                PrimeCard(
                    accent = pAccent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = s.gameName,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                ProfileChip(s.profile)
                            }
                            Text(dateStr, fontFamily = MonoFontFamily, color = TextSecondaryDark, fontSize = 11.sp)
                        }
                        if (s.durationSec > 0) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${s.durationSec / 60}m ${s.durationSec % 60}d",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ApexEmerald
                                )
                                if (s.avgFps > 0) {
                                    Text(
                                        text = "${s.avgFps} FPS • ${s.maxTemp}°C",
                                        fontFamily = MonoFontFamily,
                                        color = TextSecondaryDark,
                                        fontSize = 11.sp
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
fun OverlayTabContent(config: OverlayConfig, onChange: (OverlayConfig) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item { OverlayLivePreviewBar(config) }

        item {
            PrimeCard(
                accent = ApexEmerald,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "Metrik yang ditampilkan",
                        fontFamily = DisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    ConfigSwitch("FPS", config.showFps, { onChange(config.copy(showFps = it)) }, icon = Icons.Filled.Speed, iconTint = ApexEmerald)
                    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    ConfigSwitch("CPU", config.showCpu, { onChange(config.copy(showCpu = it)) }, icon = Icons.Filled.Memory, iconTint = NeonCyan)
                    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    ConfigSwitch("GPU", config.showGpu, { onChange(config.copy(showGpu = it)) }, icon = Icons.Filled.Layers, iconTint = NeonCyan)
                    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    ConfigSwitch("RAM tersedia", config.showRam, { onChange(config.copy(showRam = it)) }, icon = Icons.Filled.Memory, iconTint = ApexEmerald)
                    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    ConfigSwitch("Suhu baterai", config.showTemp, { onChange(config.copy(showTemp = it)) }, icon = Icons.Filled.Thermostat, iconTint = NeonAmber)
                    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    ConfigSwitch("Baterai", config.showBattery, { onChange(config.copy(showBattery = it)) }, icon = Icons.Filled.BatteryChargingFull, iconTint = ApexEmerald)
                }
            }
        }

        item {
            PrimeCard(
                accent = NeonCyan,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Tampilan HUD", fontFamily = DisplayFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ukuran teks", color = TextSecondaryDark, fontSize = 13.sp)
                        Text("${config.textSizeSp} sp", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = ApexEmerald, fontSize = 13.sp)
                    }
                    Slider(
                        value = config.textSizeSp.toFloat(),
                        onValueChange = { onChange(config.copy(textSizeSp = it.roundToInt())) },
                        valueRange = 9f..16f,
                        steps = 6,
                        colors = primeSliderColors(ApexEmerald)
                    )
                    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Kepekatan latar", color = TextSecondaryDark, fontSize = 13.sp)
                        Text("${config.opacityPercent}%", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 13.sp)
                    }
                    Slider(
                        value = config.opacityPercent.toFloat(),
                        onValueChange = { onChange(config.copy(opacityPercent = it.roundToInt())) },
                        valueRange = 40f..100f,
                        colors = primeSliderColors(NeonCyan)
                    )
                }
            }
        }

        item {
            Text(
                text = "Perubahan otomatis diterapkan ke overlay yang sedang berjalan (maks. 2 detik). Peringatan suhu ≥ 42°C, baterai ≤ 15%, dan FPS rendah tetap aktif.",
                color = TextSecondaryDark,
                fontSize = 11.5.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailBottomSheet(
    game: GameItem,
    profile: String,
    sensiVersion: Int,
    onDismiss: () -> Unit,
    onUpdateProfile: (String) -> Unit,
    onOpenSensi: () -> Unit,
    onPlayNow: () -> Unit
) {
    var selectedProfile by remember(game.pkg) { mutableStateOf(profile) }
    val ctx = LocalContext.current
    var script by remember(game.pkg) { mutableStateOf(PrimeStore.gameScript(ctx, game.pkg)) }
    val isFreeFire = game.pkg == FreeFirePackages.FREE_FIRE || game.pkg == FreeFirePackages.FREE_FIRE_MAX
    val savedSensi = remember(game.pkg, sensiVersion) { PrimeStore.loadSensi(ctx, game.pkg) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = ShellPackageLoader.loadFromUris(ctx.contentResolver, listOf(uri))
            val first = result.candidates.firstOrNull()
            if (first != null) {
                PrimeStore.setGameScript(ctx, game.pkg, first.fileName, first.content)
                script = PrimeStore.gameScript(ctx, game.pkg)
            } else {
                Toast.makeText(ctx, result.errorMessage ?: "Skrip .sh tidak valid.", Toast.LENGTH_LONG).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PrimeSurfaceMid,
        contentColor = TextPrimaryDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GameIcon(game, 54.dp, accent = primeProfileAccent(selectedProfile))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = game.name,
                        fontFamily = DisplayFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = game.pkg,
                        fontFamily = MonoFontFamily,
                        color = TextSecondaryDark,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ProfileChip(selectedProfile, showIcon = true)
            }

            Text("Profil performa game", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimaryDark)
            ProfilePicker(selectedProfile) { p ->
                selectedProfile = p
                onUpdateProfile(p)
            }
            Text(PROFILES[selectedProfile] ?: "", color = TextSecondaryDark, fontSize = 12.sp)

            HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Filled.Code, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(17.dp))
                Text("Skrip otomatis (.sh)", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimaryDark)
            }
            Text(
                text = script?.let { "Terpasang: ${it.name}. Dijalankan sebelum game dibuka." }
                    ?: "Belum ada. Skrip dijalankan otomatis tiap kali game dibuka dari sini.",
                color = TextSecondaryDark,
                fontSize = 12.sp
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                ) {
                    Text(if (script == null) "Pilih .sh" else "Ganti .sh", fontWeight = FontWeight.SemiBold)
                }
                if (script != null) {
                    OutlinedButton(
                        onClick = { PrimeStore.clearGameScript(ctx, game.pkg); script = null },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorDark),
                        border = BorderStroke(1.dp, ErrorDark.copy(alpha = 0.45f))
                    ) {
                        Text("Hapus", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isFreeFire) {
                HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, tint = PrimeGold, modifier = Modifier.size(17.dp))
                    Text("Sensitivitas Free Fire", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimaryDark)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimeSurfaceLow,
                    border = BorderStroke(1.dp, PrimeOutline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = savedSensi?.let {
                            "Umum ${it.generalSensi} • Red Dot ${it.redDotSensi} • 2x ${it.scope2xSensi} • 4x ${it.scope4xSensi} • AWM ${it.awmSensi} • DPI ${it.dpiRecommendation}"
                        } ?: "Kalibrasi singkat untuk mendapatkan rekomendasi sensitivitas sesuai gaya sentuhanmu.",
                        fontFamily = if (savedSensi != null) MonoFontFamily else null,
                        color = if (savedSensi != null) PrimeGold else TextSecondaryDark,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                OutlinedButton(
                    onClick = onOpenSensi,
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimeGold),
                    border = BorderStroke(1.dp, PrimeGold.copy(alpha = 0.45f))
                ) {
                    Text(if (savedSensi == null) "Kalibrasi sensitivitas" else "Kalibrasi ulang", fontWeight = FontWeight.SemiBold)
                }
            }

            GameAutoProfileSection(game.pkg)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimaryDark),
                    border = BorderStroke(1.dp, PrimeOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Tutup", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onPlayNow,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexEmerald,
                        contentColor = ApexEmeraldOn
                    ),
                    modifier = Modifier
                        .weight(2f)
                        .height(48.dp)
                        .testTag("game_prime_play_now_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Main sekarang", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}


@Composable
private fun CrosshairLivePreviewBox(config: CrosshairConfig) {
    val baseColor = CROSSHAIR_COLORS[config.colorHex] ?: Color(0xFF00FF88)
    val fgColor = baseColor.copy(alpha = (config.opacityPct.coerceIn(35, 100) / 100f))
    val outlineColor = Color.Black.copy(alpha = (config.opacityPct.coerceIn(35, 100) / 100f) * 0.85f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF091118)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Grid halus
            val gridPaint = Color.White.copy(alpha = 0.05f)
            val step = 18.dp.toPx()
            var gx = step
            while (gx < w) {
                drawLine(gridPaint, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += step
            }
            var gy = step
            while (gy < h) {
                drawLine(gridPaint, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += step
            }

            val cx = w / 2f + config.offsetX.toFloat()
            val cy = h / 2f + config.offsetY.toFloat()
            val r = (config.sizeDp / 2f).dp.toPx()
            val gap = config.gapDp.dp.toPx()
            val stroke = config.thicknessDp.dp.toPx().coerceAtLeast(2f)

            fun drawPass(col: Color, sw: Float, dotPad: Float) {
                when (config.style) {
                    0 -> drawCircle(col, radius = ((config.thicknessDp + 1).dp.toPx()).coerceAtLeast(3f) + dotPad, center = Offset(cx, cy))
                    2 -> {
                        drawCircle(col, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
                        drawCircle(col, radius = 2.dp.toPx() + dotPad, center = Offset(cx, cy))
                    }
                    3 -> {
                        val d = r * 0.78f
                        val g = gap * 0.78f
                        drawLine(col, Offset(cx - d, cy - d), Offset(cx - g, cy - g), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx + g, cy + g), Offset(cx + d, cy + d), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx - d, cy + d), Offset(cx - g, cy + g), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx + g, cy - g), Offset(cx + d, cy - d), strokeWidth = sw, cap = StrokeCap.Round)
                        drawCircle(col, radius = 1.dp.toPx() + dotPad, center = Offset(cx, cy))
                    }
                    4 -> {
                        drawLine(col, Offset(cx - r, cy), Offset(cx - gap, cy), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx + gap, cy), Offset(cx + r, cy), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + r), strokeWidth = sw, cap = StrokeCap.Round)
                        drawCircle(col, radius = 1.dp.toPx() + dotPad, center = Offset(cx, cy))
                    }
                    else -> {
                        drawLine(col, Offset(cx - r, cy), Offset(cx - gap, cy), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx + gap, cy), Offset(cx + r, cy), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx, cy - r), Offset(cx, cy - gap), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + r), strokeWidth = sw, cap = StrokeCap.Round)
                    }
                }
            }

            if (config.outlineEnabled) {
                drawPass(outlineColor, stroke + 2.dp.toPx(), 1.dp.toPx())
            }
            drawPass(fgColor, stroke, 0f)
        }

        Text(
            text = "PREVIEW",
            color = TextSecondaryDark.copy(alpha = 0.65f),
            fontSize = 9.sp,
            fontFamily = MonoFontFamily,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )
    }
}

@Composable
private fun CrosshairSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = TextPrimaryDark, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(valueText, color = ApexEmerald, fontSize = 11.sp, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range
        )
    }
}


@Composable
private fun TierLockedFeatureCard(
    title: String,
    subtitle: String,
    requiredTier: String,
    onUpgrade: () -> Unit
) {
    val badgeColor = if (requiredTier == "PRO") PrimeGold else NeonCyan
    PrimeCard(accent = badgeColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(title, color = TextPrimaryDark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        color = badgeColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = requiredTier,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(subtitle, color = TextSecondaryDark, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onUpgrade,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Buka Key", color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
private fun AddManualGameDialog(
    customGames: Set<String>,
    onToggleCustomGame: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<InstalledGameApp>?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            runCatching { GameSpaceManager(ctx).loadLauncherApps(emptySet()) }.getOrDefault(emptyList())
        }
    }

    val filtered = remember(apps, query, customGames) {
        val list = apps.orEmpty()
        val q = query.trim().lowercase()
        val matching = if (q.isEmpty()) list else list.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
        matching.sortedWith(
            compareByDescending<InstalledGameApp> { it.packageName in customGames }
                .thenBy { it.isDetectedGame }
                .thenBy { it.appName.lowercase() }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PrimeSurfaceLow,
        titleContentColor = TextPrimaryDark,
        textContentColor = TextPrimaryDark,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tambah Game Manual",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimaryDark
                    )
                    Text(
                        text = "Pilih aplikasi dari perangkat untuk dimasukkan ke Pustaka Game.",
                        fontSize = 11.sp,
                        color = TextSecondaryDark
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Cari nama aplikasi atau package...", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = ApexEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Hapus",
                                tint = TextSecondaryDark,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { query = "" }
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ApexEmerald,
                        unfocusedBorderColor = PrimeOutline,
                        focusedTextColor = TextPrimaryDark,
                        unfocusedTextColor = TextPrimaryDark,
                        cursorColor = ApexEmerald
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                when {
                    apps == null -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = ApexEmerald,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Memuat daftar aplikasi...", color = TextSecondaryDark, fontSize = 12.sp)
                    }
                    filtered.isEmpty() -> Text(
                        text = "Tidak ada aplikasi yang cocok.",
                        color = TextSecondaryDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                    else -> LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val isAdded = app.packageName in customGames
                            val isAuto = app.isDetectedGame
                            val bmp = remember(app.packageName) {
                                runCatching { app.icon?.toBitmap(72, 72)?.asImageBitmap() }.getOrNull()
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAdded) ApexEmerald.copy(alpha = 0.12f) else PrimeSurfaceMid,
                                border = BorderStroke(
                                    1.dp,
                                    if (isAdded) ApexEmerald.copy(alpha = 0.5f) else PrimeOutlineSoft
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isAuto) { onToggleCustomGame(app.packageName) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = app.appName,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PrimeSurfaceHigh,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.SportsEsports,
                                                    contentDescription = null,
                                                    tint = ApexEmerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            color = TextPrimaryDark,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            color = TextSecondaryDark,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    when {
                                        isAuto -> Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = NeonCyan.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Otomatis",
                                                color = NeonCyan,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        isAdded -> Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ApexEmerald.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.5f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = ApexEmerald,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Hapus",
                                                    color = ApexEmerald,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        else -> Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PrimeSurfaceHigh,
                                            border = BorderStroke(1.dp, PrimeOutline)
                                        ) {
                                            Text(
                                                text = "+ Tambah",
                                                color = TextPrimaryDark,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Selesai", color = ApexEmerald, fontWeight = FontWeight.Bold)
            }
        }
    )
}
