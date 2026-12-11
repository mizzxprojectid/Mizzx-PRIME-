package com.example.gamespace

import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.adb.AdbConnectionState
import com.example.ui.ShellBridgeViewModel
import com.example.data.GamePerformanceProfile
import com.example.ffsensi.ui.SensiCalibratorDialog
import com.example.tweak.TextureTarget
import com.example.data.PreferencesManager
import com.example.data.WirelessPreferences
import com.example.tweak.NonRootGamingTweakManager
import com.example.tweak.RootGamingTweakManager
import com.example.tweak.TextureTweakManager
import com.example.ui.screens.NonRootGamingScreen
import com.example.ui.screens.RootGamingScreen
import com.example.ui.screens.TextureTweakScreen
import com.example.license.LicenseManager
import com.example.license.LicenseResult
import com.example.license.LicenseTier
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldBright
import com.example.ui.theme.ApexEmeraldDeep
import com.example.ui.theme.ApexEmeraldOn
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavIndicatorDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PrimeBlack
import com.example.ui.theme.PrimeBrandMark
import com.example.ui.theme.PrimeCard
import com.example.ui.theme.PrimeOutline
import com.example.ui.theme.PrimeSurfaceHigh
import com.example.ui.theme.PrimeSurfaceLow
import com.example.ui.theme.ShellBridgeTheme
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.apexBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable

// true  = setelah saklar MODE PRIME + intro, langsung masuk dashboard (tanpa layar Home/Launch kedua).
// false = tampilkan lagi layar Home + energi/iklan + animasi Launch seperti semula.
const val SKIP_HOME_SCREEN = true

val PROFILES = mapOf(
    "Hemat" to "Batasi 60 FPS dan turunkan suhu. Baterai lebih awet.",
    "Seimbang" to "Performa stabil untuk sebagian besar game.",
    "Turbo" to "FPS maksimal. Suhu dan baterai lebih terkuras."
)
val TOGGLES = listOf(
    "Blokir notifikasi",
    "Bersihkan RAM",
    "Kunci kecerahan layar",
    "Tolak panggilan masuk",
    "Layar 120 Hz",
    "Overlay game (FPS, CPU, GPU, RAM, terminal)"
)

/** Satu game terpasang (hasil deteksi aplikasi game saja). */
data class GameItem(val pkg: String, val name: String, val icon: ImageBitmap?)

/** Memuat daftar aplikasi GAME saja (kategori game / flag game / paket game dikenal). Panggil dari thread background. */
fun loadInstalledGames(ctx: Context): List<GameItem> {
    val customPkgs = PrimeStore.customGames(ctx)
    return GameSpaceManager(ctx).loadLauncherApps(emptySet())
        .filter { it.isDetectedGame || it.packageName in customPkgs }
        .map { app ->
            GameItem(
                pkg = app.packageName,
                name = app.appName,
                icon = runCatching { app.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
            )
        }
}

@Serializable
data class SessionRecord(
    val gameName: String,
    val timestamp: Long,
    val durationSec: Int,
    val avgFps: Int,
    val maxTemp: Int,
    val profile: String,
    val pkg: String = ""
)

class GameSpaceMainActivity : ComponentActivity() {
    lateinit var ads: AdsManager
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Activity ini exported: tolak bila lisensi tidak valid (cegah buka langsung lewat intent).
        if (!com.example.license.LicenseManager.get(this).check().isValid) {
            startActivity(
                Intent(this, com.example.MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
            finish()
            return
        }
        ads = AdsManager.get(this).also { it.load(this) }
        val energy = EnergyManager(this)
        setContent {
            ShellBridgeTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .apexBackdrop(darkTheme = true),
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    GameSpaceAppContainer(this@GameSpaceMainActivity, energy)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Lisensi dimatikan/kedaluwarsa saat layar ini terbuka: tutup.
        if (!com.example.license.LicenseManager.get(this).check().isValid) finish()
    }
}

@Composable
fun GameSpaceAppContainer(activity: GameSpaceMainActivity, energy: EnergyManager) {
    var currentScreen by remember { mutableStateOf(if (SKIP_HOME_SCREEN) "gs" else "home") }
    var activeTab by remember { mutableStateOf("v1") } // v1: Game, v2: Mode, v5: Tweak, v3: Riwayat, v4: Overlay
    var selectedGame by remember { mutableStateOf<GameItem?>(null) }
    var globalProfile by remember { mutableStateOf("Seimbang") }
    var togglesState by remember { mutableStateOf(listOf(true, true, false, false, true, true)) }
    val prefs = remember { activity.getSharedPreferences("gs1", 0) }

    var gameProfiles by remember {
        mutableStateOf(
            prefs.all.entries
                .filter { it.key.startsWith("profile:") && it.value is String }
                .associate { it.key.removePrefix("profile:") to (it.value as String) }
        )
    }

    var sessions by remember { mutableStateOf(PrimeStore.loadSessions(activity)) }
    val saveHistory = { list: List<SessionRecord> ->
        sessions = list
        PrimeStore.saveSessions(activity, list)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) sessions = PrimeStore.loadSessions(activity)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var pins by remember { mutableStateOf(PrimeStore.pins(activity)) }
    var customGames by remember { mutableStateOf(PrimeStore.customGames(activity)) }
    var overlayConfig by remember { mutableStateOf(PrimeStore.loadOverlayConfig(activity)) }
    var sensiGame by remember { mutableStateOf<GameItem?>(null) }
    var sensiVersion by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    var games by remember { mutableStateOf<List<GameItem>?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(reloadKey) {
        games = null
        games = withContext(Dispatchers.IO) {
            runCatching { loadInstalledGames(activity) }.getOrDefault(emptyList())
        }
    }

    val manager = remember { GameSpaceManager(activity) }
    var telemetry by remember { mutableStateOf<GameHardwareTelemetry?>(null) }
    LaunchedEffect(currentScreen) {
        if (currentScreen == "gs") {
            while (true) {
                telemetry = withContext(Dispatchers.IO) { runCatching { manager.readTelemetry() }.getOrNull() }
                delay(4000)
            }
        }
    }

    val full = currentScreen != "home"
    LaunchedEffect(currentScreen) {
        activity.requestedOrientation = if (full) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        val c = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (full) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
    }

    val exitGameSpace = {
        activity.stopService(Intent(activity, OverlayService::class.java))
        gameModeOff(activity)
        if (SKIP_HOME_SCREEN) activity.finish() else currentScreen = "home"
    }

    BackHandler(currentScreen == "gs") { exitGameSpace() }

    val gameSpacePrefs by remember(activity) { PreferencesManager(activity).preferences }.collectAsStateWithLifecycle(initialValue = WirelessPreferences())
    val playGame: (GameItem) -> Unit = playGame@{ game ->
        val profile = gameProfiles[game.pkg] ?: globalProfile
        val overlayOn = togglesState.getOrElse(5) { true }
        if (overlayOn && !android.provider.Settings.canDrawOverlays(activity)) {
            Toast.makeText(
                activity,
                "Izinkan \"Tampil di atas aplikasi lain\" dulu agar overlay game muncul, lalu tekan Main lagi.",
                Toast.LENGTH_LONG
            ).show()
            activity.startActivity(
                Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${activity.packageName}")
                )
            )
            return@playGame
        }
        selectedGame = null
        gameModeOn(activity, togglesState[0], togglesState[1])
        val ts = System.currentTimeMillis()
        val textureProfile = gameSpacePrefs.textureSession
        val usesTextureSession = textureProfile.enabled && game.pkg in textureProfile.packages
        val rootProfile = gameSpacePrefs.rootGaming
        val usesRootGaming = rootProfile.enabled && RootAccessManager.isRootActive(activity)
        val rootRestoreScript = if (usesRootGaming) RootGamingTweakManager.buildRestoreScript(rootProfile) else ""
        val nonRootProfile = gameSpacePrefs.nonRootGaming
        val usesNonRootGaming = nonRootProfile.enabled
        val nonRootRestoreScript = if (usesNonRootGaming) {
            NonRootGamingTweakManager.buildRestoreScript(nonRootProfile, game.pkg)
        } else ""
        if (overlayOn) {
            ContextCompat.startForegroundService(
                activity,
                Intent(activity, OverlayService::class.java)
                    .putExtra(OverlayService.EXTRA_SESSION_TS, ts)
                    .putExtra(OverlayService.EXTRA_GAME_PKG, game.pkg)
                    .putExtra(OverlayService.EXTRA_KEEP_SCREEN_ON, PrimeStore.keepScreenOn(activity, game.pkg))
                    .putExtra(OverlayService.EXTRA_TEXTURE_SESSION_ACTIVE, usesTextureSession)
                    .putExtra(OverlayService.EXTRA_TEXTURE_SESSION_TEXTURE_ENABLED, textureProfile.textureEnabled)
                    .putExtra(OverlayService.EXTRA_ROOT_RESTORE_SCRIPT, rootRestoreScript)
                    .putExtra(OverlayService.EXTRA_ROOT_THERMAL_ACTIVE, usesRootGaming && rootProfile.smartThermal)
                    .putExtra(OverlayService.EXTRA_NON_ROOT_RESTORE_SCRIPT, nonRootRestoreScript)
            )
        }
        saveHistory(listOf(SessionRecord(game.name, ts, 0, 0, 0, profile, game.pkg)) + sessions)

        val script = PrimeStore.gameScript(activity, game.pkg)
        val animScale = PrimeStore.animScale(activity, game.pkg)
        val hz = PrimeStore.refreshRate(activity, game.pkg)
        val bright = PrimeStore.brightnessPercent(activity, game.pkg)
        val dns = PrimeStore.dnsPreset(activity, game.pkg)
        val dpiDp = PrimeStore.dpiScale(activity, game.pkg)
        val smooth = PrimeStore.smoothUi(activity, game.pkg)
        val tuning = when (profile) {
            "Hemat" -> GamePerformanceProfile.BATTERY_SAVER
            "Turbo" -> GamePerformanceProfile.PRO_GAMING
            else -> GamePerformanceProfile.BALANCED
        }
        scope.launch {
            val sh = OverlayShell(activity)
            try {
                val applyTuning = overlayOn && sh.isPrivileged()
                if (!applyTuning && (animScale != "1.0" || hz != "default" || bright > 0 || dns != "default" || dpiDp != "default" || smooth)) {
                    Toast.makeText(
                        activity,
                        "Aktifkan Overlay & Shizuku agar skala animasi, refresh rate, Smooth UI, kecerahan, & DNS diterapkan.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                if (applyTuning || script != null) {
                    Toast.makeText(activity, "Menyiapkan ${game.name}…", Toast.LENGTH_SHORT).show()
                    withTimeoutOrNull(12_000L) {
                        if (applyTuning) {
                            sh.runScript(
                                GameSpaceManager.buildTuningScript(
                                    profile = tuning,
                                    fastAnimations = false,
                                    targetGamePackage = game.pkg,
                                    enableGameMode = true,
                                    animationScaleOverride = animScale,
                                    refreshRateHz = hz,
                                    brightnessPercent = bright,
                                    dnsPreset = dns,
                                    targetWidthDp = dpiDp,
                                    smoothUi = smooth
                                )
                            ).collect { }
                        }
                        if (usesTextureSession && sh.isPrivileged()) {
                            val rawTexCmds = TextureTweakManager.buildSessionApplyCommands(
                                profile = textureProfile,
                                packageName = game.pkg,
                                includeLightMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                            )
                            val texCmds = if (usesRootGaming && rootProfile.useResetprop) {
                                RootGamingTweakManager.wrapSetpropWithResetprop(rawTexCmds)
                            } else {
                                rawTexCmds
                            }
                            if (texCmds.isNotEmpty()) {
                                val safePkg = TextureTweakManager.sanitizePackages(listOf(game.pkg)).firstOrNull()
                                val withForceStop = if (safePkg != null) texCmds + "am force-stop $safePkg 2>/dev/null || pkill -f $safePkg 2>/dev/null || true" else texCmds
                                sh.runScript(withForceStop.joinToString("\n")).collect { }
                            }
                        }
                        if (usesNonRootGaming) {
                            val nonRootApply = NonRootGamingTweakManager.buildApplyScript(nonRootProfile, game.pkg)
                            if (nonRootApply.isNotBlank()) {
                                sh.runScript(nonRootApply).collect { }
                            }
                        }
                        if (usesRootGaming && sh.hasRoot) {
                            val rootApply = RootGamingTweakManager.buildApplyScript(rootProfile, game.pkg)
                            if (rootApply.isNotBlank()) {
                                sh.runScript(rootApply).collect { }
                            }
                        }
                        script?.let { sh.runScript(it.content).collect { } }
                    }
                } else if ((usesTextureSession && sh.isPrivileged()) || (usesNonRootGaming && sh.isPrivileged()) || (usesRootGaming && sh.hasRoot)) {
                    withTimeoutOrNull(6_000L) {
                        if (usesTextureSession && sh.isPrivileged()) {
                            val rawTexCmds = TextureTweakManager.buildSessionApplyCommands(
                                profile = textureProfile,
                                packageName = game.pkg,
                                includeLightMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                            )
                            val texCmds = if (usesRootGaming && rootProfile.useResetprop) {
                                RootGamingTweakManager.wrapSetpropWithResetprop(rawTexCmds)
                            } else {
                                rawTexCmds
                            }
                            if (texCmds.isNotEmpty()) {
                                val safePkg = TextureTweakManager.sanitizePackages(listOf(game.pkg)).firstOrNull()
                                val withForceStop = if (safePkg != null) texCmds + "am force-stop $safePkg 2>/dev/null || pkill -f $safePkg 2>/dev/null || true" else texCmds
                                sh.runScript(withForceStop.joinToString("\n")).collect { }
                            }
                        }
                        if (usesNonRootGaming && sh.isPrivileged()) {
                            val nonRootApply = NonRootGamingTweakManager.buildApplyScript(nonRootProfile, game.pkg)
                            if (nonRootApply.isNotBlank()) {
                                sh.runScript(nonRootApply).collect { }
                            }
                        }
                        if (usesRootGaming && sh.hasRoot) {
                            val rootApply = RootGamingTweakManager.buildApplyScript(rootProfile, game.pkg)
                            if (rootApply.isNotBlank()) {
                                sh.runScript(rootApply).collect { }
                            }
                        }
                    }
                }
            } finally {
                sh.dispose()
            }
            val launchIntent = activity.packageManager.getLaunchIntentForPackage(game.pkg)
            if (launchIntent != null) {
                activity.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                Toast.makeText(activity, "Tidak bisa membuka ${game.name}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val lastPlayed: GameItem? = sessions.firstOrNull { it.pkg.isNotBlank() }
        ?.let { rec -> games?.firstOrNull { it.pkg == rec.pkg } }

    Box(Modifier.fillMaxSize()) {
        val licenseState by remember(activity) { LicenseManager.get(activity) }.state.collectAsStateWithLifecycle()
        val activeTier = (licenseState as? LicenseResult.Valid)?.info?.tier
        val isUnlimitedEnergy = activeTier?.allows(LicenseTier.STANDARD) == true

        when (currentScreen) {
            "home" -> HomeScreen(
                energy = energy,
                isUnlimitedEnergy = isUnlimitedEnergy,
                tierLabel = activeTier?.label ?: "Free",
                onLaunch = { currentScreen = "launch" },
                onWatchAd = {
                    energy.sync()
                    if (energy.cooldownSec > 0) {
                        Toast.makeText(activity, "Tunggu ${energy.cooldownSec} detik lagi untuk isi ulang.", Toast.LENGTH_SHORT).show()
                        return@HomeScreen
                    }
                    activity.ads.show(
                        activity = activity,
                        onReward = {
                            if (energy.add()) {
                                Toast.makeText(activity, "+1 energi ditambahkan", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(activity, "Tunggu ${energy.cooldownSec} detik lagi untuk isi ulang.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onNone = {
                            Toast.makeText(activity, "Iklan belum siap, coba lagi sebentar", Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                onBackToMain = { activity.finish() }
            )
            "launch" -> LaunchAnimationScreen { currentScreen = "gs" }
            else -> GameSpaceDashboard(
                activity = activity,
                activeTab = activeTab,
                onTabChange = { activeTab = it },
                globalProfile = globalProfile,
                onProfileChange = { globalProfile = it },
                toggles = togglesState,
                onToggleChange = { idx, v ->
                    val mutable = togglesState.toMutableList()
                    mutable[idx] = v
                    togglesState = mutable
                },
                sessions = sessions,
                onClearHistory = { saveHistory(emptyList()) },
                games = games,
                telemetry = telemetry,
                gameProfiles = gameProfiles,
                pins = pins,
                lastPlayed = lastPlayed,
                overlayConfig = overlayConfig,
                onOverlayConfigChange = {
                    overlayConfig = it
                    PrimeStore.saveOverlayConfig(activity, it)
                },
                onTogglePin = { pkg -> pins = PrimeStore.setPinned(activity, pkg, pkg !in pins) },
                customGames = customGames,
                onToggleCustomGame = { pkg ->
                    customGames = PrimeStore.setCustomGame(activity, pkg, pkg !in customGames)
                    reloadKey++
                },
                onQuickPlay = playGame,
                onSelectGame = { selectedGame = it },
                onRefresh = { reloadKey++ },
                onExit = exitGameSpace
            )
        }

        selectedGame?.let { game ->
            val profile = gameProfiles[game.pkg] ?: globalProfile
            GameDetailBottomSheet(
                game = game,
                profile = profile,
                sensiVersion = sensiVersion,
                onDismiss = { selectedGame = null },
                onUpdateProfile = { p ->
                    gameProfiles = gameProfiles + (game.pkg to p)
                    prefs.edit().putString("profile:${game.pkg}", p).apply()
                },
                onOpenSensi = { sensiGame = game },
                onPlayNow = { playGame(game) }
            )
        }

        sensiGame?.let { g ->
            SensiCalibratorDialog(
                onDismiss = { sensiGame = null },
                onSaveRecommendation = { rec ->
                    PrimeStore.saveSensi(activity, g.pkg, rec)
                    sensiVersion++
                    sensiGame = null
                    Toast.makeText(activity, "Rekomendasi sensitivitas disimpan.", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
fun HomeScreen(
    energy: EnergyManager,
    isUnlimitedEnergy: Boolean = false,
    tierLabel: String = "Free",
    onLaunch: () -> Unit,
    onWatchAd: () -> Unit,
    onBackToMain: () -> Unit
) {
    LaunchedEffect(Unit) {
        energy.sync()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .apexBackdrop(darkTheme = true)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimeBrandMark(Modifier.size(30.dp))
                Text(
                    text = "Mizzx PRIME",
                    fontFamily = DisplayFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
            }
            TextButton(onClick = onBackToMain) {
                Text("Keluar", color = ApexEmerald, fontWeight = FontWeight.Bold)
            }
        }
        Text("Siap masuk ke mode konsol gaming.", color = TextSecondaryDark, fontSize = 14.sp)

        PrimeCard(
            accent = ApexEmerald,
            shape = RoundedCornerShape(20.dp),
            showSubtleGrid = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GAME PRIME",
                        fontFamily = DisplayFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ApexEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = ApexEmerald, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (isUnlimitedEnergy) "Unlimited" else "${energy.e}/$MAXE",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = ApexEmerald
                            )
                        }
                    }
                }
                Text(
                    text = "Mode khusus bermain game dengan kontrol performa, notifikasi senyap, dan overlay telemetri real-time.",
                    color = TextSecondaryDark,
                    fontSize = 13.sp
                )

                // Tombol Launch Engine Utama di atas
                Button(
                    enabled = isUnlimitedEnergy || energy.e >= 1,
                    onClick = { if (isUnlimitedEnergy || energy.spend()) onLaunch() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexEmerald,
                        contentColor = ApexEmeraldOn
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUnlimitedEnergy || energy.e >= 1) "Launch GAME PRIME" else "Energi Habis", fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = ApexEmerald.copy(alpha =.2f), thickness = 0.75.dp)

                // Tampilan Energi dan Batere Stamina di bawah Launch Engine
                if (isUnlimitedEnergy) {
                    Text(
                        text = "Energi Unlimited • Aktif untuk paket $tierLabel",
                        fontFamily = MonoFontFamily,
                        color = ApexEmerald,
                        fontSize = 12.sp
                    )
                } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(MAXE) { i ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (i < energy.e) {
                                            Brush.horizontalGradient(listOf(ApexEmeraldBright, ApexEmeraldDeep))
                                        } else {
                                            Brush.horizontalGradient(listOf(PrimeSurfaceHigh, PrimeSurfaceHigh))
                                        }
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (energy.e >= MAXE) {
                                "Energi Penuh (${energy.e}/$MAXE)"
                            } else {
                                "Energi ${energy.e}/$MAXE • Tonton iklan untuk isi"
                            },
                            fontFamily = MonoFontFamily,
                            color = TextSecondaryDark,
                            fontSize = 12.sp
                        )

                        if (energy.e < MAXE) {
                            LaunchedEffect(energy.cooldownSec > 0) {
                                while (energy.cooldownSec > 0) {
                                    delay(1_000L)
                                    energy.sync()
                                }
                            }
                            val inCooldown = energy.cooldownSec > 0
                            TextButton(
                                onClick = onWatchAd,
                                enabled = !inCooldown,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = if (inCooldown) TextSecondaryDark else NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (inCooldown) "Tunggu ${energy.cooldownSec}d" else "Isi +1 Iklan",
                                    color = if (inCooldown) TextSecondaryDark else NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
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
fun LaunchAnimationScreen(onComplete: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1600, easing = LinearEasing))
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBlack)
            .apexBackdrop(darkTheme = true)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val path = Path()
                    val sweepBrush = Brush.linearGradient(
                        listOf(
                            Color.Transparent,
                            ApexEmerald.copy(alpha = 0.28f),
                            NeonCyan.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        val t = (progress.value / 0.42f).coerceIn(0f, 1f)
                        if (t < 1f) {
                            val w = size.width
                            val h = size.height
                            val x = -w * 0.6f + w * 2.2f * t
                            path.reset()
                            path.moveTo(x + w * 0.15f, 0f)
                            path.lineTo(x + w * 0.72f, 0f)
                            path.lineTo(x + w * 0.57f, h)
                            path.lineTo(x, h)
                            path.close()
                            drawPath(path, brush = sweepBrush)
                        }
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val contentAlpha = ((progress.value - 0.15f) / 0.22f).coerceIn(0f, 1f)
            PrimeBrandMark(
                modifier = Modifier
                    .size(56.dp)
                    .alpha(contentAlpha)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "GAME PRIME",
                fontFamily = DisplayFontFamily,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp,
                color = TextPrimaryDark,
                modifier = Modifier.alpha(contentAlpha)
            )
            Text(
                text = "APEX CONSOLE HUD",
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
                color = ApexEmerald,
                modifier = Modifier.alpha(contentAlpha * 0.85f)
            )
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(PrimeSurfaceHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(((progress.value - 0.30f) / 0.60f).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(ApexEmerald, NeonCyan)))
                )
            }
        }
    }
}

@Composable
fun GameSpaceDashboard(
    activity: GameSpaceMainActivity,
    activeTab: String,
    onTabChange: (String) -> Unit,
    globalProfile: String,
    onProfileChange: (String) -> Unit,
    toggles: List<Boolean>,
    onToggleChange: (Int, Boolean) -> Unit,
    sessions: List<SessionRecord>,
    onClearHistory: () -> Unit,
    games: List<GameItem>?,
    telemetry: GameHardwareTelemetry?,
    gameProfiles: Map<String, String>,
    pins: Set<String>,
    lastPlayed: GameItem?,
    overlayConfig: OverlayConfig,
    onOverlayConfigChange: (OverlayConfig) -> Unit,
    onTogglePin: (String) -> Unit,
    customGames: Set<String>,
    onToggleCustomGame: (String) -> Unit,
    onQuickPlay: (GameItem) -> Unit,
    onSelectGame: (GameItem) -> Unit,
    onRefresh: () -> Unit,
    onExit: () -> Unit
) {
    val shellViewModel: ShellBridgeViewModel = viewModel()
    val vmTelemetry by shellViewModel.gameTelemetry.collectAsStateWithLifecycle()
    val vmInstalledApps by shellViewModel.installedApps.collectAsStateWithLifecycle()
    val vmIsBoostingRam by shellViewModel.isBoostingRam.collectAsStateWithLifecycle()
    val vmPreferences by shellViewModel.preferences.collectAsStateWithLifecycle()
    val vmIsExecuting by shellViewModel.isExecuting.collectAsStateWithLifecycle()
    val vmConnectionState by shellViewModel.connectionState.collectAsStateWithLifecycle()
    val vmShizukuStatus by shellViewModel.shizukuStatus.collectAsStateWithLifecycle()
    val vmFfInstalledGames by shellViewModel.ffInstalledGames.collectAsStateWithLifecycle()
    val vmSensiPreset by shellViewModel.sensiPreset.collectAsStateWithLifecycle()
    val vmSensiTargetPackage by shellViewModel.sensiTargetPackage.collectAsStateWithLifecycle()
    val vmIsSensiExecuting by shellViewModel.isSensiExecuting.collectAsStateWithLifecycle()
    val vmSensiProgressText by shellViewModel.sensiProgressText.collectAsStateWithLifecycle()
    val vmLatestSensiRec by shellViewModel.latestSensiRecommendation.collectAsStateWithLifecycle()
    var showTextureScreen by rememberSaveable { mutableStateOf(false) }
    var showRootScreen by rememberSaveable { mutableStateOf(false) }
    var showNonRootScreen by rememberSaveable { mutableStateOf(false) }

    if (showNonRootScreen) {
        BackHandler { showNonRootScreen = false }
        val activeGame = games.orEmpty().firstOrNull { it.pkg == lastPlayed?.pkg } ?: games.orEmpty().firstOrNull()
        val selfPackage = activity.packageName
        Box(
            modifier = Modifier
                .fillMaxSize()
                .apexBackdrop(darkTheme = true)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            NonRootGamingScreen(
                profile = vmPreferences.nonRootGaming,
                targetGameName = activeGame?.name ?: "Game Target",
                targetPackageName = activeGame?.pkg ?: "com.mobile.legends",
                availableApps = vmInstalledApps
                    .filter { it.packageName != selfPackage }
                    .map {
                        TextureTarget(
                            packageName = it.packageName,
                            appName = it.appName,
                            isKnownGame = it.isDetectedGame ||
                                it.packageName in TextureTweakManager.FREE_FIRE_PACKAGES
                        )
                    },
                isBridgeReady = (vmConnectionState is AdbConnectionState.Connected) || vmShizukuStatus.isReady,
                isExecuting = vmIsExecuting,
                onProfileChange = shellViewModel::setNonRootGamingProfile,
                onRunShellScript = { script ->
                    if (script.isNotBlank()) shellViewModel.executeShellCommands(listOf(script), false)
                },
                onBack = { showNonRootScreen = false }
            )
        }
        return
    }

    if (showRootScreen) {
        BackHandler { showRootScreen = false }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .apexBackdrop(darkTheme = true)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RootGamingScreen(
                profile = vmPreferences.rootGaming,
                onProfileChange = shellViewModel::setRootGamingProfile,
                onBack = { showRootScreen = false },
                onRestoreNow = { script ->
                    if (script.isNotBlank()) shellViewModel.executeShellCommands(listOf(script), false)
                }
            )
        }
        return
    }

    if (showTextureScreen) {
        BackHandler { showTextureScreen = false }
        val activeGame = games.orEmpty().firstOrNull { it.pkg == lastPlayed?.pkg } ?: games.orEmpty().firstOrNull()
        val selfPackage = activity.packageName
        Box(
            modifier = Modifier
                .fillMaxSize()
                .apexBackdrop(darkTheme = true)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            TextureTweakScreen(
                targetGameName = activeGame?.name ?: "Game Target",
                targetPackageName = activeGame?.pkg ?: "com.mobile.legends",
                availableTargets = vmInstalledApps
                    .filter { it.packageName != selfPackage }
                    .map {
                        TextureTarget(
                            packageName = it.packageName,
                            appName = it.appName,
                            isKnownGame = it.isDetectedGame ||
                                it.packageName in TextureTweakManager.FREE_FIRE_PACKAGES
                        )
                    },
                sessionProfile = vmPreferences.textureSession,
                onSessionProfileChange = shellViewModel::setTextureSession,
                isBridgeReady = (vmConnectionState is AdbConnectionState.Connected) || vmShizukuStatus.isReady,
                isExecuting = vmIsExecuting,
                onBack = { showTextureScreen = false },
                onExecuteShellCommands = { commands, restartGame ->
                    shellViewModel.executeShellCommands(commands, restartGame)
                },
                executeShellAndGetOutput = { cmd -> shellViewModel.executeSingleCommandString(cmd).second }
            )
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .apexBackdrop(darkTheme = true)
            .safeDrawingPadding()
    ) {
        NavigationRail(
            modifier = Modifier.width(88.dp),
            containerColor = PrimeSurfaceLow.copy(alpha = 0.92f),
            header = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ApexEmerald.copy(alpha = 0.12f))
                            .border(1.dp, ApexEmerald.copy(alpha = 0.42f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PrimeBrandMark(Modifier.size(24.dp))
                    }
                    Text(
                        text = "PRIME+",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = ApexEmerald
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RailTab(activeTab == "v1", "Game", Icons.Filled.SportsEsports, "game_prime_rail_game") { onTabChange("v1") }
                RailTab(activeTab == "v2", "Mode", Icons.Filled.Tune, "game_prime_rail_mode") { onTabChange("v2") }
                RailTab(activeTab == "v6", "Tools", Icons.Filled.RocketLaunch, "game_prime_rail_tools") { onTabChange("v6") }
                RailTab(activeTab == "v5", "Tweak", Icons.Filled.Speed, "game_prime_rail_tweak") { onTabChange("v5") }
                RailTab(activeTab == "v3", "Riwayat", Icons.Filled.History, "game_prime_rail_history") { onTabChange("v3") }
                RailTab(activeTab == "v4", "Overlay", Icons.Filled.Layers, "game_prime_rail_overlay") { onTabChange("v4") }
            }
        }

        VerticalDivider(
            thickness = 1.dp,
            color = PrimeOutline.copy(alpha = 0.45f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "GAME PRIME",
                                fontFamily = DisplayFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp,
                                color = TextPrimaryDark
                            )
                            ProfileChip(globalProfile, showIcon = true)
                        }
                        Text(
                            text = when (activeTab) {
                                "v2" -> "CONSOLE HUD • PROFIL & OTOMATISASI"
                                "v6" -> "CONSOLE HUD • PRO TOOLS & TUNING"
                                "v5" -> "CONSOLE HUD • TWEAK LAYAR & BIDIKAN"
                                "v3" -> "CONSOLE HUD • ANALITIK SESI"
                                "v4" -> "CONSOLE HUD • OVERLAY REAL-TIME"
                                else -> "CONSOLE HUD • APEX EMERALD EDITION"
                            },
                            fontFamily = MonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                            color = TextSecondaryDark
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeTab == "v1") {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = PrimeSurfaceLow,
                            border = BorderStroke(1.dp, PrimeOutline.copy(alpha = 0.65f))
                        ) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("game_prime_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Segarkan daftar game",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onExit,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimaryDark),
                        border = BorderStroke(1.dp, PrimeOutline.copy(alpha = 0.75f)),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("game_prime_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            tint = ApexEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Keluar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                Crossfade(
                    targetState = activeTab,
                    animationSpec = tween(180),
                    label = "game_prime_tab"
                ) { tab ->
                    when (tab) {
                        "v2" -> ModeTabContent(globalProfile, onProfileChange, toggles, onToggleChange)
                        "v5" -> TweakTabContent(games, lastPlayed)
                        "v6" -> ProToolsTabContent(
                            games = games,
                            lastPlayed = lastPlayed,
                            gameTelemetry = vmTelemetry,
                            installedApps = vmInstalledApps,
                            isBoostingRam = vmIsBoostingRam,
                            preferences = vmPreferences,
                            isBridgeReady = (vmConnectionState is AdbConnectionState.Connected) || vmShizukuStatus.isReady,
                            onBoostGameRam = shellViewModel::boostGameRam,
                            onExecuteShellCommands = shellViewModel::executeShellCommands,
                            onRunSingleShellCommand = { cmd -> shellViewModel.executeSingleCommandString(cmd).second },
                            onSmartSwitchProfileChange = shellViewModel::setSmartSwitchProfile,
                            onTouchBoostConfigChange = shellViewModel::setTouchBoostConfig,
                            onFrozenPackagesChange = shellViewModel::setFrozenPackages,
                            onGamingDnsPresetChange = shellViewModel::setGamingDnsPreset,
                            isExecuting = vmIsExecuting,
                            onTextureSessionChange = shellViewModel::setTextureSession,
                            ffInstalledGames = vmFfInstalledGames,
                            sensiPreset = vmSensiPreset,
                            sensiTargetPackage = vmSensiTargetPackage,
                            isSensiExecuting = vmIsSensiExecuting,
                            sensiProgressText = vmSensiProgressText,
                            latestSensiRecommendation = vmLatestSensiRec,
                            onRefreshFreeFireGames = { shellViewModel.refreshFreeFireGames(activity) },
                            onSelectSensiPreset = shellViewModel::setSensiPreset,
                            onSelectSensiTargetPackage = shellViewModel::setSensiTargetPackage,
                            onSaveSensiRecommendation = shellViewModel::saveSensiRecommendation,
                            onApplyFreeFireSensi = { shellViewModel.applyFreeFireSensiProfile(activity) },
                            onRestoreFreeFireSensi = shellViewModel::restoreFreeFireSensiProfile,
                            onCleanFreeFireCache = shellViewModel::cleanFreeFireGameCache,
                            onOpenTextureMenu = { showTextureScreen = true },
                            onRootGamingChange = shellViewModel::setRootGamingProfile,
                            onOpenRootMenu = { showRootScreen = true },
                            onNonRootGamingChange = shellViewModel::setNonRootGamingProfile,
                            onOpenNonRootMenu = { showNonRootScreen = true }
                        )
                        "v3" -> HistoryTabContent(sessions, onClearHistory)
                        "v4" -> OverlayTabContent(overlayConfig, onOverlayConfigChange)
                        else -> GameTabContent(
                            games = games,
                            telemetry = telemetry,
                            gameProfiles = gameProfiles,
                            globalProfile = globalProfile,
                            pins = pins,
                            customGames = customGames,
                            lastPlayed = lastPlayed,
                            onTogglePin = onTogglePin,
                            onToggleCustomGame = onToggleCustomGame,
                            onQuickPlay = onQuickPlay,
                            onSelectGame = onSelectGame
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RailTab(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
        label = {
            Text(
                text = label,
                fontFamily = DisplayFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                maxLines = 1
            )
        },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = ApexEmerald,
            selectedTextColor = ApexEmerald,
            indicatorColor = NavIndicatorDark,
            unselectedIconColor = TextSecondaryDark,
            unselectedTextColor = TextSecondaryDark
        ),
        modifier = Modifier.testTag(tag)
    )
}

fun gameModeOn(ctx: Context, dnd: Boolean, clean: Boolean) {
    val nm = ctx.getSystemService(NotificationManager::class.java)
    if (dnd && nm?.isNotificationPolicyAccessGranted == true) {
        val prefs = ctx.getSharedPreferences("gs1", 0)
        if (!prefs.contains("prev_dnd")) {
            prefs.edit().putInt("prev_dnd", nm.currentInterruptionFilter).apply()
        }
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }
    if (clean) {
        val am = ctx.getSystemService(ActivityManager::class.java)
        val whitelist = PrimeStore.ramWhitelist(ctx)
        ctx.packageManager.getInstalledApplications(0)
            .filter {
                (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                    it.packageName != ctx.packageName &&
                    !whitelist.contains(it.packageName)
            }
            .forEach { am?.killBackgroundProcesses(it.packageName) }
    }
}

fun gameModeOff(ctx: Context) {
    val nm = ctx.getSystemService(NotificationManager::class.java)
    if (nm?.isNotificationPolicyAccessGranted == true) {
        val prefs = ctx.getSharedPreferences("gs1", 0)
        val prev = prefs.getInt("prev_dnd", NotificationManager.INTERRUPTION_FILTER_ALL)
        if (prefs.contains("prev_dnd")) {
            nm.setInterruptionFilter(
                if (prev == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
                    NotificationManager.INTERRUPTION_FILTER_ALL
                } else {
                    prev
                }
            )
            prefs.edit().remove("prev_dnd").apply()
        }
    }
}