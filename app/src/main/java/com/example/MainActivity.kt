package com.example

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.key
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cloud.CloudSyncRepository
import com.example.cloud.CloudSyncViewModel
import com.example.cloud.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.adb.AdbConnectionState
import androidx.lifecycle.lifecycleScope
import com.example.license.LicenseGate
import com.example.license.LicenseManager
import com.example.license.LicenseResult
import com.example.license.LicenseTier
import com.example.license.TierLockedScreen
import com.example.stats.UserStats
import kotlinx.coroutines.launch
import com.example.prime.AppOpenSplash
import com.example.ui.ShellBridgeViewModel
import com.example.ui.components.InAppFpsOverlay
import com.example.ui.navigation.ConnectRoute
import com.example.ui.navigation.FeatureRoute
import com.example.ui.navigation.HistoryRoute
import com.example.ui.navigation.OptimizerRoute
import com.example.ui.navigation.LicensePackagesRoute
import com.example.ui.navigation.ProductsRoute
import com.example.ui.navigation.ScriptsRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.TerminalRoute
import com.example.gamespace.RootAccessManager
import com.example.ui.navigation.StandardSuiteRoute
import com.example.ui.navigation.TopLevelDestination
import com.example.ui.navigation.WirelessRoute
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.FeatureScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OptimizerScreen
import com.example.ui.screens.DeviceStatusCard
import com.example.ui.screens.PresetSelectionCard
import com.example.ui.screens.ModuleToggleCard
import com.example.ui.screens.TargetGamesCard
import com.example.ui.screens.PreviewAndExecuteCard
import com.example.ui.screens.BackupManagerSection
import com.example.ui.screens.BenchmarkSection
import com.example.optimizer.model.OptimizerModule
import com.example.optimizer.model.OptimizerPreset
import com.example.ui.screens.LicensePackagesScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ScriptsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ProBoostEngineCard
import com.example.ui.screens.StandardSuiteScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.WirelessDebugScreen
import com.example.ui.theme.PrimeBrandMark
import com.example.ui.theme.ShellBridgeTheme
import com.example.ui.theme.apexBackdrop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch { UserStats.registerIfNeeded(applicationContext) }
        setContent {
            // Intro hanya tampil sekali saat aplikasi dibuka (tidak diulang saat layar diputar).
            var showIntro by rememberSaveable { mutableStateOf(true) }
            var mountContent by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                if (!mountContent) {
                    withFrameNanos { }
                    mountContent = true
                }
            }
            Box(Modifier.fillMaxSize()) {
                if (mountContent || !showIntro) {
                    LicenseGate { FirebaseAuthGate() }
                }
                if (showIntro) {
                    AppOpenSplash(onFinished = { showIntro = false })
                }
            }
        }
    }
}

@Composable
private fun FirebaseAuthGate() {
    val context = LocalContext.current
    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    val currentUser = if (firebaseAuth != null) {
        firebaseAuth.authStateFlow()
            .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser).value
    } else {
        null
    }
    val uid = currentUser?.uid?.takeIf { it.isNotBlank() }

    val shellViewModel: ShellBridgeViewModel = viewModel()
    val cloudSyncViewModel: CloudSyncViewModel? = if (firebaseAuth != null) {
        val sessionKey = uid ?: "public"
        key(sessionKey) {
            val vm: CloudSyncViewModel = viewModel(
                key = "cloud_$sessionKey",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CloudSyncViewModel(CloudSyncRepository(db), uid)
                    }
                }
            )

            if (uid != null) {
                LaunchedEffect(uid) {
                    val version = runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0"
                    vm.ensureUserRegistered(
                        displayName = currentUser.displayName,
                        appVersion = version,
                        sdk = Build.VERSION.SDK_INT
                    )
                }
            }
            vm
        }
    } else {
        null
    }

    ShellBridgeApp(
        viewModel = shellViewModel,
        cloudSyncViewModel = cloudSyncViewModel
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShellBridgeApp(
    viewModel: ShellBridgeViewModel = viewModel(),
    cloudSyncViewModel: CloudSyncViewModel? = null
) {
    val context = LocalContext.current
    val navController = rememberNavController()

    // Android 13+: izin notifikasi harus diminta saat runtime. Tanpa ini notifikasi pairing
    // Wireless ADB dan notifikasi layanan Game Turbo/Overlay tidak muncul.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()
    val isSystemFpsOverlayRunning by viewModel.isSystemFpsOverlayRunning.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val hasUsageStatsPermission by viewModel.hasUsageStatsPermission.collectAsStateWithLifecycle()
    val activeTurboGameName by viewModel.activeTurboGameName.collectAsStateWithLifecycle()
    val isBoostingRam by viewModel.isBoostingRam.collectAsStateWithLifecycle()
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val licenseManager = remember(context) { LicenseManager.get(context) }
    val licenseResult by licenseManager.state.collectAsStateWithLifecycle()
    val activeTier = (licenseResult as? LicenseResult.Valid)?.info?.tier ?: LicenseTier.FREE
    val pendingShellLoad by viewModel.pendingShellLoad.collectAsStateWithLifecycle()
    val isExecuting by viewModel.isExecuting.collectAsStateWithLifecycle()




    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshShizukuStatus()
                viewModel.refreshOverlayPermission(context)
                viewModel.refreshGameSpaceState()
                viewModel.tryAutoReconnectAdb(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            val isAlreadyConnected = viewModel.connectionState.value is AdbConnectionState.Connected
            if (isAlreadyConnected && message.contains("tidak ditemukan", ignoreCase = true)) {
                return@collect
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateTo: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isTopLevel = TopLevelDestination.entries.any { destination ->
        currentDestination?.hasRoute(destination.route::class) == true
    }

    LaunchedEffect(Unit) { RootAccessManager.init(context) }
    val rootActivated by RootAccessManager.isActivated.collectAsStateWithLifecycle()
    val bridgeLevel = if (rootActivated) {
        3
    } else {
        (if (shizukuStatus.isReady) 1 else 0) +
            (if (connectionState is AdbConnectionState.Connected) 1 else 0)
    }

    ShellBridgeTheme(darkTheme = preferences.darkTheme) {
        val configuration = LocalConfiguration.current
        val isWideScreen = configuration.screenWidthDp >= 840
        Box(
            modifier = Modifier
                .fillMaxSize()
                .apexBackdrop(preferences.darkTheme)
        ) {

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrimeBrandMark(
                                    modifier = Modifier.size(34.dp),
                                    primaryColor = MaterialTheme.colorScheme.primary,
                                    secondaryColor = MaterialTheme.colorScheme.secondary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Mizzx PRIME",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(
                                                0.75.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            )
                                        ) {
                                            Text(
                                                text = "+",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "GAME PRIME • SHELL ADB",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            letterSpacing = 1.2.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        },
                        actions = {
                            val badgeColor = when (bridgeLevel) {
                                3 -> Color(0xFFF4B860)
                                2 -> MaterialTheme.colorScheme.primary
                                1 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = CircleShape,
                                color = badgeColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Text(
                                        text = if (bridgeLevel > 0) "LV $bridgeLevel" else "IDLE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = badgeColor
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.setDarkTheme(!preferences.darkTheme) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_toggle_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (preferences.darkTheme) {
                                                Icons.Filled.LightMode
                                            } else {
                                                Icons.Filled.DarkMode
                                            },
                                            contentDescription = "Ganti tema",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f)
                        )
                    )
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
                    )
                }
            },
            bottomBar = {
                if (isTopLevel && !isWideScreen) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            tonalElevation = 0.dp
                        ) {
                            TopLevelDestination.entries.forEach { destination ->
                                val selected = currentDestination?.hasRoute(destination.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(destination.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = destination.label,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = destination.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 0.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(destination.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isTopLevel && isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hasRoute(destination.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = { Text(destination.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ConnectRoute,
                    modifier = Modifier.weight(1f),
                    enterTransition = { fadeIn(tween(140)) },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { ExitTransition.None }
                ) {
                    composable<ConnectRoute> {
                        val isConnecting by viewModel.isConnectingDialog.collectAsStateWithLifecycle()
                        val keyFingerprint by viewModel.keyFingerprint.collectAsStateWithLifecycle()
                        val isWirelessPaired by viewModel.isWirelessPaired.collectAsStateWithLifecycle()
                        ConnectScreen(
                            shizukuStatus = shizukuStatus,
                            wirelessConnectionState = connectionState,
                            scriptsCount = scripts.size,
                            isExecuting = isExecuting,
                            isConnecting = isConnecting,
                            isPaired = isWirelessPaired,
                            keyFingerprint = keyFingerprint,
                            onRequestShizukuPermission = viewModel::requestShizukuPermission,
                            onRefreshShizuku = viewModel::refreshShizukuStatus,
                            onOpenShizukuApp = viewModel::openShizukuApp,
                            onNavigateToScripts = { navigateTo(ScriptsRoute) },
                            onNavigateToFeature = { navigateTo(FeatureRoute) },
                            onNavigateToWireless = { navController.navigate(WirelessRoute) { launchSingleTop = true } },
                            onOpenStandardSuite = { navController.navigate(StandardSuiteRoute) { launchSingleTop = true } },
                            onStartAdbConnection = viewModel::startAutoAdbConnection,
                            onDisconnectAdb = viewModel::disconnectAdb,
                            onSendPairingNotification = { viewModel.sendPairingNotification(context) }
                        )
                    }

                    composable<WirelessRoute> {
                        val discovered by viewModel.discoveredServices.collectAsStateWithLifecycle()
                        val discovering by viewModel.isDiscovering.collectAsStateWithLifecycle()
                        val pairingUiState by viewModel.pairingState.collectAsStateWithLifecycle()
                        val wirelessLog by viewModel.wirelessActivity.collectAsStateWithLifecycle()
                        val isConnecting by viewModel.isConnectingDialog.collectAsStateWithLifecycle()
                        val isWirelessPaired by viewModel.isWirelessPaired.collectAsStateWithLifecycle()
                        WirelessDebugScreen(
                            connectionState = connectionState,
                            services = discovered,
                            isDiscovering = discovering,
                            pairingState = pairingUiState,
                            activity = wirelessLog,
                            onBack = { navController.popBackStack() },
                            onStartDiscovery = viewModel::startDiscovery,
                            onRestartDiscovery = viewModel::restartDiscovery,
                            onOpenDeveloperSettings = { viewModel.openDeveloperSettings(context) },
                            onSendPairingNotification = { viewModel.sendPairingNotification(context) },
                            onPair = viewModel::pairDevice,
                            onDisconnect = viewModel::disconnectAdb,
                            onClearActivity = viewModel::clearWirelessActivity,
                            onClearPairingState = viewModel::clearPairingState,
                            isConnecting = isConnecting,
                            isPaired = isWirelessPaired,
                            onStartAdbConnection = viewModel::startAutoAdbConnection,
                            onConnect = viewModel::connectToAdb
                        )
                    }

                    composable<ScriptsRoute> {
                        val activeWebUiSession by viewModel.activeWebUiSession.collectAsStateWithLifecycle()
                        ScriptsScreen(
                            scripts = scripts,
                            pendingShellLoad = pendingShellLoad,
                            isConnected = (connectionState is AdbConnectionState.Connected) || shizukuStatus.isReady || rootActivated,
                            isExecuting = isExecuting,
                            onRunScript = { script, arg ->
                                viewModel.runScript(script, actionArg = arg)
                                navigateTo(TerminalRoute)
                            },
                            onRunAllAutoRun = {
                                viewModel.runAllAutoRunScripts()
                                navigateTo(TerminalRoute)
                            },
                            onToggleAutoRun = viewModel::toggleScriptAutoRun,
                            onSaveScript = viewModel::saveScript,
                            onDeleteScript = viewModel::deleteScript,
                            onLoadShellUris = { uris ->
                                viewModel.loadShellFromUris(context.contentResolver, uris)
                            },
                            onToggleLoadedCandidate = viewModel::toggleLoadedCandidate,
                            onSetAllLoadedCandidatesSelected = viewModel::setAllLoadedCandidatesSelected,
                            onConfirmLoadedShell = { autoRun, runNow ->
                                viewModel.confirmPendingShellLoad(autoRun, runNow)
                                if (runNow) navigateTo(TerminalRoute)
                            },
                            onDismissLoadedShell = viewModel::dismissPendingShellLoad,
                            onImportAxManager = { viewModel.importAxManagerPlugins() },
                            builtinPresets = viewModel.builtinPresets,
                            activeWebUiSession = activeWebUiSession,
                            onOpenWebUi = { script -> viewModel.openPluginWebUi(script) },
                            onDismissWebUi = { viewModel.dismissPluginWebUi() },
                            onExecuteWebUiCommand = { cmd, modDir -> viewModel.executeWebUiCommandBlocking(cmd, modDir) },
                            onNavigateToProducts = { navController.navigate(ProductsRoute) { launchSingleTop = true } }
                        )
                    }

                    composable<StandardSuiteRoute> {
                        if (!activeTier.allows(LicenseTier.STANDARD)) {
                            TierLockedScreen(
                                featureName = "Standard Suite (Eksklusif Key Standard)",
                                requiredTier = LicenseTier.STANDARD,
                                currentTier = activeTier,
                                onUpgradeClick = {
                                    navController.navigate(LicensePackagesRoute(highlightTier = LicenseTier.STANDARD.name)) {
                                        launchSingleTop = true
                                    }
                                },
                                onManageKeyClick = { navigateTo(SettingsRoute) }
                            )
                        } else {
                            StandardSuiteScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<TerminalRoute> {
                        val terminalLines by viewModel.terminalLines.collectAsStateWithLifecycle()
                        val lastExitCode by viewModel.lastExitCode.collectAsStateWithLifecycle()
                        val lastDurationMs by viewModel.lastDurationMs.collectAsStateWithLifecycle()
                        TerminalScreen(
                            connectionState = connectionState,
                            shizukuStatus = shizukuStatus,
                            executionBackend = preferences.executionBackend,
                            terminalLines = terminalLines,
                            isExecuting = isExecuting,
                            lastExitCode = lastExitCode,
                            lastDurationMs = lastDurationMs,
                            fontSizeSp = preferences.terminalFontSizeSp,
                            onRunCommand = viewModel::runShellCommand,
                            onStopExecution = viewModel::cancelExecution,
                            onClearTerminal = viewModel::clearTerminal
                        )
                    }

                    composable<FeatureRoute> {
                        val fpsMetrics by viewModel.fpsMetrics.collectAsStateWithLifecycle()
                        val gameTelemetry by viewModel.gameTelemetry.collectAsStateWithLifecycle()
                        val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
                        val optimizerPreset by viewModel.optimizerPreset.collectAsStateWithLifecycle()
                        val optimizerSelectedModules by viewModel.optimizerSelectedModules.collectAsStateWithLifecycle()
                        val optimizerTargetPackages by viewModel.optimizerTargetPackages.collectAsStateWithLifecycle()
                        val optimizerPreviewItems by viewModel.optimizerPreviewItems.collectAsStateWithLifecycle()
                        val isOptimizerExecuting by viewModel.isOptimizerExecuting.collectAsStateWithLifecycle()
                        val optimizerProgressEvent by viewModel.optimizerProgressEvent.collectAsStateWithLifecycle()
                        val optimizerRunSummary by viewModel.optimizerRunSummary.collectAsStateWithLifecycle()
                        val optimizerBackups by viewModel.optimizerBackups.collectAsStateWithLifecycle()
                        val optimizerLogs by viewModel.optimizerLogs.collectAsStateWithLifecycle()
                        val optimizerBenchmarks by viewModel.optimizerBenchmarks.collectAsStateWithLifecycle()
                        val isBenchmarking by viewModel.isBenchmarking.collectAsStateWithLifecycle()
                        val benchmarkProgressText by viewModel.benchmarkProgressText.collectAsStateWithLifecycle()
                        val benchmarkLiveState by viewModel.benchmarkLiveState.collectAsStateWithLifecycle()
                        val benchmarkDetails by viewModel.benchmarkDetails.collectAsStateWithLifecycle()
                        val stressTestResult by viewModel.stressTestResult.collectAsStateWithLifecycle()
                        val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
                        val ffInstalledGames by viewModel.ffInstalledGames.collectAsStateWithLifecycle()
                        val sensiPreset by viewModel.sensiPreset.collectAsStateWithLifecycle()
                        val sensiTargetPackage by viewModel.sensiTargetPackage.collectAsStateWithLifecycle()
                        val isSensiExecuting by viewModel.isSensiExecuting.collectAsStateWithLifecycle()
                        val sensiProgressText by viewModel.sensiProgressText.collectAsStateWithLifecycle()
                        val latestSensiRecommendation by viewModel.latestSensiRecommendation.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) {
                            viewModel.refreshFreeFireGames(context)
                        }
                        FeatureScreen(
                            fpsMetrics = fpsMetrics,
                            gameTelemetry = gameTelemetry,
                            installedApps = installedApps,
                            isBoostingRam = isBoostingRam,
                            preferences = preferences,
                            systemOverlayRunning = isSystemFpsOverlayRunning,
                            hasOverlayPermission = hasOverlayPermission,
                            activeTurboGameName = activeTurboGameName,
                            isAdbConnected = connectionState is AdbConnectionState.Connected,
                            isShizukuReady = shizukuStatus.isReady,
                            optimizerPreset = optimizerPreset,
                            optimizerSelectedModules = optimizerSelectedModules,
                            optimizerTargetPackages = optimizerTargetPackages,
                            optimizerPreviewItems = optimizerPreviewItems,
                            isOptimizerExecuting = isOptimizerExecuting,
                            optimizerProgressEvent = optimizerProgressEvent,
                            optimizerRunSummary = optimizerRunSummary,
                            optimizerBackups = optimizerBackups,
                            optimizerLogs = optimizerLogs,
                            optimizerBenchmarks = optimizerBenchmarks,
                            isBenchmarking = isBenchmarking,
                            benchmarkProgressText = benchmarkProgressText,
                            onToggleSystemOverlay = { enable ->
                                viewModel.toggleSystemFpsOverlay(context, enable)
                            },
                            onSelectSourceMode = viewModel::setFpsSourceMode,
                            onOpenOverlaySettings = {
                                viewModel.openOverlayPermissionSettings(context)
                            },
                            onBoostGameRam = viewModel::boostGameRam,
                            onSelectOptimizerPreset = viewModel::setOptimizerPreset,
                            onToggleOptimizerModule = viewModel::toggleOptimizerModule,
                            onToggleOptimizerTargetPackage = viewModel::toggleOptimizerTargetPackage,
                            onSelectAllOptimizerPackages = viewModel::selectAllOptimizerPackages,
                            onClearOptimizerPackages = viewModel::clearOptimizerPackages,
                            onPrepareOptimizerPreview = viewModel::prepareOptimizerPreview,
                            onStartOptimization = viewModel::startOptimizerRun,
                            onRestoreAllOptimizerBackups = viewModel::restoreAllOptimizerBackups,
                            onRunBenchmark = viewModel::runBenchmarkTest,
                            onExecuteShellCommands = viewModel::executeShellCommands,
                            onRunSingleShellCommand = { cmd -> viewModel.executeSingleCommandString(cmd).second },
                            onSmartSwitchProfileChange = viewModel::setSmartSwitchProfile,
                            onTouchBoostConfigChange = viewModel::setTouchBoostConfig,
                            onFrozenPackagesChange = viewModel::setFrozenPackages,
                            onGamingDnsPresetChange = viewModel::setGamingDnsPreset,
                            onToggleInAppFpsOverlay = viewModel::setInAppFpsOverlay,
                            ffInstalledGames = ffInstalledGames,
                            sensiPreset = sensiPreset,
                            sensiTargetPackage = sensiTargetPackage,
                            isSensiExecuting = isSensiExecuting,
                            sensiProgressText = sensiProgressText,
                            latestSensiRecommendation = latestSensiRecommendation,
                            onRefreshFreeFireGames = { viewModel.refreshFreeFireGames(context) },
                            onSelectSensiPreset = viewModel::setSensiPreset,
                            onSelectSensiTargetPackage = viewModel::setSensiTargetPackage,
                            onSaveSensiRecommendation = viewModel::saveSensiRecommendation,
                            onApplyFreeFireSensi = { viewModel.applyFreeFireSensiProfile(context) },
                            onRestoreFreeFireSensi = viewModel::restoreFreeFireSensiProfile,
                            onCleanFreeFireCache = viewModel::cleanFreeFireGameCache
                        )
                    }

                    composable<HistoryRoute> {
                        val logs by viewModel.logs.collectAsStateWithLifecycle()
                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = { Text("Riwayat Eksekusi") },
                                    navigationIcon = {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Kembali"
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            }
                        ) { historyPadding ->
                            HistoryScreen(
                                logs = logs,
                                onClearHistory = viewModel::clearHistory,
                                modifier = Modifier.padding(historyPadding)
                            )
                        }
                    }

                    composable<ProductsRoute> {
                        ProductsScreen(onBack = { navController.popBackStack() })
                    }

                    composable<LicensePackagesRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<LicensePackagesRoute>()
                        LicensePackagesScreen(
                            currentTier = activeTier,
                            highlightTier = args.highlightTier,
                            onBack = { navController.popBackStack() },
                            onManageKeyClick = { navigateTo(SettingsRoute) }
                        )
                    }

                    composable<OptimizerRoute> {
                        if (!activeTier.allows(LicenseTier.PRO)) {
                            TierLockedScreen(
                                featureName = "Game Optimizer & Boost",
                                requiredTier = LicenseTier.PRO,
                                currentTier = activeTier,
                                onUpgradeClick = {
                                    navController.navigate(LicensePackagesRoute(highlightTier = LicenseTier.PRO.name)) {
                                        launchSingleTop = true
                                    }
                                },
                                onManageKeyClick = { navigateTo(SettingsRoute) }
                            )
                        } else {
                        val gameTelemetry by viewModel.gameTelemetry.collectAsStateWithLifecycle()
                        val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
                        val optimizerPreset by viewModel.optimizerPreset.collectAsStateWithLifecycle()
                        val optimizerSelectedModules by viewModel.optimizerSelectedModules.collectAsStateWithLifecycle()
                        val optimizerTargetPackages by viewModel.optimizerTargetPackages.collectAsStateWithLifecycle()
                        val optimizerPreviewItems by viewModel.optimizerPreviewItems.collectAsStateWithLifecycle()
                        val isOptimizerExecuting by viewModel.isOptimizerExecuting.collectAsStateWithLifecycle()
                        val optimizerProgressEvent by viewModel.optimizerProgressEvent.collectAsStateWithLifecycle()
                        val optimizerRunSummary by viewModel.optimizerRunSummary.collectAsStateWithLifecycle()
                        val optimizerBackups by viewModel.optimizerBackups.collectAsStateWithLifecycle()
                        val optimizerLogs by viewModel.optimizerLogs.collectAsStateWithLifecycle()
                        val optimizerBenchmarks by viewModel.optimizerBenchmarks.collectAsStateWithLifecycle()
                        val isBenchmarking by viewModel.isBenchmarking.collectAsStateWithLifecycle()
                        val benchmarkProgressText by viewModel.benchmarkProgressText.collectAsStateWithLifecycle()
                        val benchmarkLiveState by viewModel.benchmarkLiveState.collectAsStateWithLifecycle()
                        val benchmarkDetails by viewModel.benchmarkDetails.collectAsStateWithLifecycle()
                        val stressTestResult by viewModel.stressTestResult.collectAsStateWithLifecycle()
                        val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
                        val logs by viewModel.logs.collectAsStateWithLifecycle()
                        val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
                        val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()

                        val isBridgeReady = rootActivated || connectionState is AdbConnectionState.Connected || shizukuStatus.isReady
                        val privilegeLabel = when {
                            rootActivated -> "Root Superuser (LV 3)"
                            connectionState is AdbConnectionState.Connected -> "Wireless ADB"
                            shizukuStatus.isReady -> "Shizuku Privileged"
                            else -> "Belum Siap"
                        }

                        var searchQuery by remember { mutableStateOf("") }
                        val filteredGames = remember(installedApps, searchQuery) {
                            if (searchQuery.isBlank()) installedApps
                            else installedApps.filter {
                                it.appName.contains(searchQuery, ignoreCase = true) ||
                                it.packageName.contains(searchQuery, ignoreCase = true)
                            }
                        }

                        OptimizerScreen(
                            backupCount = optimizerBackups.size,
                            optimizerTabContent = {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    DeviceStatusCard(
                                        isBridgeReady = isBridgeReady,
                                        privilegeLabel = privilegeLabel,
                                        telemetry = gameTelemetry
                                    )
                                    ProBoostEngineCard(
                                        targetPackages = optimizerTargetPackages,
                                        installedApps = installedApps,
                                        onToggleTargetPackage = viewModel::toggleOptimizerTargetPackage
                                    )
                                    PresetSelectionCard(
                                        selectedPreset = optimizerPreset,
                                        onSelectPreset = viewModel::setOptimizerPreset
                                    )
                                    ModuleToggleCard(
                                        selectedModules = optimizerSelectedModules,
                                        onToggleModule = viewModel::toggleOptimizerModule
                                    )
                                    TargetGamesCard(
                                        allGames = installedApps,
                                        filteredGames = filteredGames,
                                        targetPackages = optimizerTargetPackages,
                                        searchQuery = searchQuery,
                                        onSearchChange = { searchQuery = it },
                                        onToggleTargetPackage = viewModel::toggleOptimizerTargetPackage,
                                        onSelectAllPackages = viewModel::selectAllOptimizerPackages,
                                        onClearPackages = viewModel::clearOptimizerPackages
                                    )
                                    PreviewAndExecuteCard(
                                        isBridgeReady = isBridgeReady,
                                        selectedPreset = optimizerPreset,
                                        previewTweaks = optimizerPreviewItems,
                                        isExecuting = isOptimizerExecuting,
                                        progressEvent = optimizerProgressEvent,
                                        runSummary = optimizerRunSummary,
                                        onPreparePreview = viewModel::prepareOptimizerPreview,
                                        onStartClick = viewModel::startOptimizerRun,
                                        onRestoreAllClick = viewModel::restoreAllOptimizerBackups
                                    )
                                }
                            },
                            cadanganTabContent = {
                                BackupManagerSection(
                                    backups = optimizerBackups,
                                    onRestoreAllClick = viewModel::restoreAllOptimizerBackups
                                )
                            },
                            benchmarkTabContent = {
                                BenchmarkSection(
                                    installedGames = installedApps,
                                    benchmarks = optimizerBenchmarks,
                                    isBenchmarking = isBenchmarking,
                                    benchmarkProgressText = benchmarkProgressText,
                                    onRunBenchmark = viewModel::runBenchmarkTest,
                                    benchmarkLiveState = benchmarkLiveState,
                                    benchmarkDetails = benchmarkDetails,
                                    stressTestResult = stressTestResult,
                                    hardwareInfo = hardwareInfo,
                                    onRunStressTest = { pkg, name -> viewModel.runStressTest(pkg, name) },
                                    onStopBenchmark = viewModel::stopBenchmarkOrStress,
                                    onRefreshHardware = viewModel::refreshHardwareInfo,
                                    onClearBenchmarks = viewModel::clearBenchmarkHistory
                                )
                            },
                            riwayatTabContent = {
                                HistoryScreen(
                                    logs = logs,
                                    onClearHistory = viewModel::clearHistory
                                )
                            }
                        )
                        }
                    }

                    composable<SettingsRoute> {
                        val logs by viewModel.logs.collectAsStateWithLifecycle()
                        val keyFingerprint by viewModel.keyFingerprint.collectAsStateWithLifecycle()
                        val isFirebaseSignedIn = cloudSyncViewModel?.isSignedIn == true
                        val globalUserCountState = cloudSyncViewModel?.globalUserCount
                            ?.collectAsStateWithLifecycle()?.value
                            ?: com.example.cloud.CloudUiState.Loading
                        val userProfileState = cloudSyncViewModel?.userProfile
                            ?.collectAsStateWithLifecycle()?.value
                            ?: com.example.cloud.CloudUiState.Loading

                        SettingsScreen(
                            preferences = preferences,
                            scriptsCount = scripts.size,
                            logsCount = logs.size,
                            hasOverlayPermission = hasOverlayPermission,
                            hasUsageStatsPermission = hasUsageStatsPermission,
                            keyFingerprint = keyFingerprint,
                            isFirebaseSignedIn = isFirebaseSignedIn,
                            globalUserCountState = globalUserCountState,
                            userProfileState = userProfileState,
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onSetTerminalFontSize = viewModel::setTerminalFontSizeSp,
                            onSetExecutionBackend = viewModel::setExecutionBackend,
                            onSetAutoConnectMdns = viewModel::setAutoConnectMdns,
                            onSetAutoRunScriptsOnConnect = viewModel::setAutoRunScriptsOnConnect,
                            onOpenWirelessDebug = { navController.navigate(WirelessRoute) { launchSingleTop = true } },
                            onOpenShizukuApp = viewModel::openShizukuApp,
                            onOpenDeveloperSettings = { viewModel.openDeveloperSettings(context) },
                            onOpenOverlaySettings = { viewModel.openOverlayPermissionSettings(context) },
                            onOpenUsageAccessSettings = { viewModel.openUsageAccessSettings(context) },
                            onOpenDndSettings = viewModel::openDndSettings,
                            onResetRsaIdentity = viewModel::resetRsaIdentity,
                            onClearHistory = viewModel::clearHistory,
                            onClearTerminal = {
                                viewModel.clearTerminal()
                                navigateTo(TerminalRoute)
                            },
                            onStopAllFeatures = {
                                viewModel.setInAppFpsOverlay(false)
                                viewModel.toggleSystemFpsOverlay(context, false)
                                context.stopService(android.content.Intent(context, com.example.gamespace.OverlayService::class.java))
                            },
                            onNavigateToProducts = {
                                navController.navigate(LicensePackagesRoute()) { launchSingleTop = true }
                            }
                        )
                    }
                }
            }
        }

        if (preferences.showInAppFpsOverlay) {
            val fpsMetrics by viewModel.fpsMetrics.collectAsStateWithLifecycle()
            InAppFpsOverlay(
                metrics = fpsMetrics,
                onClose = { viewModel.setInAppFpsOverlay(false) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 92.dp)
            )
        }
      }
    }
}
