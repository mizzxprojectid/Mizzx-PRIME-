package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adb.AdbConnectionState
import com.example.gamespace.AdsManager
import com.example.gamespace.EnergyManager
import com.example.gamespace.MAXE
import com.example.license.LicenseManager
import com.example.license.LicenseResult
import com.example.license.LicenseTier
import com.example.prime.PrimeIntroActivity
import com.example.prime.PrimeSwitch
import com.example.prime.SoundFx
import com.example.gamespace.RootAccessManager
import com.example.shizuku.ShizukuStatus
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldBright
import com.example.ui.theme.ApexEmeraldDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PrimeCard
import com.example.ui.theme.PrimeSectionTitle
import kotlinx.coroutines.delay

@Composable
fun ConnectScreen(
    shizukuStatus: ShizukuStatus,
    wirelessConnectionState: AdbConnectionState = AdbConnectionState.Disconnected,
    scriptsCount: Int,
    isExecuting: Boolean,
    onRequestShizukuPermission: () -> Unit,
    onRefreshShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onNavigateToScripts: () -> Unit,
    onNavigateToFeature: () -> Unit,
    onNavigateToWireless: () -> Unit = {},
    isConnecting: Boolean = false,
    isPaired: Boolean = false,
    onStartAdbConnection: () -> Unit = {},
    keyFingerprint: String? = null,
    onDisconnectAdb: () -> Unit = {},
    onSendPairingNotification: () -> Unit = {},
    onOpenStandardSuite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val statusText = when {
        !shizukuStatus.isInstalled -> "Belum terpasang"
        !shizukuStatus.isBinderAlive -> "Layanan nonaktif"
        !shizukuStatus.hasPermission -> "Perlu izin"
        else -> "Siap (${shizukuStatus.privilegeLabel})"
    }
    val statusColor = when {
        shizukuStatus.isReady -> MaterialTheme.colorScheme.primary
        !shizukuStatus.isInstalled -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    val rootContext = androidx.compose.ui.platform.LocalContext.current
    val rootScope = rememberCoroutineScope()
    LaunchedEffect(Unit) { RootAccessManager.init(rootContext) }
    val rootActive by RootAccessManager.isActivated.collectAsStateWithLifecycle()
    val rootChecking by RootAccessManager.isChecking.collectAsStateWithLifecycle()
    val rootError by RootAccessManager.lastError.collectAsStateWithLifecycle()

    val shizukuActive = shizukuStatus.isReady
    val wirelessActive = wirelessConnectionState is AdbConnectionState.Connected
    val connectionLevel = if (rootActive) {
        3
    } else {
        (if (shizukuActive) 1 else 0) + (if (wirelessActive) 1 else 0)
    }
    val levelTitle = when (connectionLevel) {
        3 -> "Root Superuser (su) • Level 3"
        2 -> "Dual Engine • Shizuku + ADB"
        1 -> "Aktif (${if (shizukuActive) "Shizuku" else "ADB Nirkabel"})"
        else -> "Siaga • Belum Terhubung"
    }
    val levelDesc = when (connectionLevel) {
        3 -> "Akses Root (su) aktif di Level 3. Semua fitur kernel, CPU/GPU governor, Drop RAM, dan optimasi penuh terbuka."
        2 -> "Shizuku dan Debug Nirkabel aktif bersamaan. Aktivasi Root (su) untuk naik ke Level 3."
        1 -> "Satu jalur non-root aktif. Aktifkan Shizuku + ADB untuk Level 2, atau aktivasi Root untuk Level 3."
        else -> "Aktifkan Shizuku / ADB Nirkabel (LV 1–2) atau Aktivasi Root (LV 3) untuk membuka kontrol sistem penuh."
    }
    val levelColor = when (connectionLevel) {
        3 -> Color(0xFFF4B860)
        2 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero GAME PRIME Deck
            item {
                PrimeCard(
                    modifier = Modifier.fillMaxWidth(),
                    accent = MaterialTheme.colorScheme.primary,
                    showSubtleGrid = true
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = if (connectionLevel > 0) "ENGINE READY" else "PRIME SUITE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "GAME PRIME",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    letterSpacing = (-0.3).sp
                                ),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Kelola game terdeteksi, kontrol performa hardware, dan akselerasi frame rate dalam satu sentuhan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        GamePrimeAnimatedBanner(
                            isEngineReady = connectionLevel > 0,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val context = LocalContext.current
                        val activity = context as? Activity
                        val energy = remember(context) { EnergyManager(context.applicationContext) }
                        val ads = remember(context) { AdsManager.get(context) }
                        var adStatusMsg by remember { mutableStateOf<String?>(null) }

                        LaunchedEffect(Unit) {
                            SoundFx.init(context.applicationContext)
                            activity?.let { ads.load(it) }
                            energy.sync()
                        }

                        // Hitung mundur jeda isi ulang (sama seperti di layar Game Space).
                        LaunchedEffect(energy.cooldownSec > 0) {
                            while (energy.cooldownSec > 0) {
                                delay(1_000L)
                                energy.sync()
                            }
                        }

                        val lifecycleOwner = LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner, energy) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    energy.sync()
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        val licenseState by remember(context) { LicenseManager.get(context) }.state.collectAsStateWithLifecycle()
                        val activeTier = (licenseState as? LicenseResult.Valid)?.info?.tier
                        val isUnlimitedEnergy = activeTier?.allows(LicenseTier.STANDARD) == true

                        PrimeSwitch(
                            label = when {
                                isUnlimitedEnergy -> "Launch Engine (Unlimited ⚡)"
                                energy.e >= 1 -> "Launch Engine (-1 ⚡)"
                                else -> "Energi Habis"
                            },
                            enabled = isUnlimitedEnergy || energy.e >= 1,
                            onActivated = {
                                if (isUnlimitedEnergy || energy.spend()) {
                                    adStatusMsg = null
                                    context.startActivity(
                                        Intent(context, PrimeIntroActivity::class.java),
                                        android.app.ActivityOptions.makeCustomAnimation(
                                            context, android.R.anim.fade_in, android.R.anim.fade_out
                                        ).toBundle()
                                    )
                                }
                            }
                        )

                        if (isUnlimitedEnergy) {
                            Text(
                                text = "Energi Unlimited • Paket ${activeTier?.label ?: "Pro"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily
                                ),
                                color = ApexEmerald
                            )
                        } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(MAXE) { i ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (i < energy.e) {
                                                    Brush.horizontalGradient(
                                                        listOf(ApexEmeraldBright, ApexEmeraldDeep)
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.surfaceContainerHighest,
                                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                                        )
                                                    )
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
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (energy.e < MAXE) {
                                    TextButton(
                                        enabled = energy.cooldownSec == 0,
                                        onClick = {
                                            adStatusMsg = null
                                            energy.sync()
                                            val act = activity
                                            when {
                                                energy.cooldownSec > 0 ->
                                                    adStatusMsg = "Tunggu ${energy.cooldownSec} detik lagi untuk isi ulang."
                                                act == null ->
                                                    adStatusMsg = "Iklan hanya tersedia di Activity."
                                                else -> ads.show(
                                                    activity = act,
                                                    onReward = {
                                                        adStatusMsg = if (energy.add()) null
                                                        else "Tunggu ${energy.cooldownSec} detik lagi untuk isi ulang."
                                                    },
                                                    onNone = {
                                                        adStatusMsg = "Iklan belum siap, coba lagi sebentar."
                                                    }
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = if (energy.cooldownSec > 0) MaterialTheme.colorScheme.onSurfaceVariant else NeonCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (energy.cooldownSec > 0) "Tunggu ${energy.cooldownSec}d" else "Isi +1 Iklan",
                                            color = if (energy.cooldownSec > 0) MaterialTheme.colorScheme.onSurfaceVariant else NeonCyan,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            if (!adStatusMsg.isNullOrBlank()) {
                                Text(
                                    text = adStatusMsg.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        }
                    }
                }
            }

            // Menu Khusus Key Standard
            item {
                val stdCyan = Color(0xFF38BDF8)
                PrimeCard(
                    modifier = Modifier.fillMaxWidth(),
                    accent = stdCyan
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Standard Suite",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Menu khusus Key Standard: Paket Esports, Auto-DNS Tercepat & Ultra Touch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onOpenStandardSuite,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = stdCyan,
                                contentColor = Color(0xFF031824)
                            )
                        ) {
                            Text("Buka", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Bridge & Level Koneksi Deck
            item {
                PrimeSectionTitle(
                    title = "Jalur Bridge Shell",
                    accent = levelColor
                )
            }

            item {
                PrimeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shizuku_status_card"),
                    accent = levelColor
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Level Koneksi",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = levelTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = levelColor
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = levelColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, levelColor.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "LV $connectionLevel / 3",
                                        color = levelColor,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshShizuku,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("refresh_shizuku_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Perbarui status")
                                }
                            }
                        }

                        // Segmented 2-step level bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(3) { step ->
                                val active = step < connectionLevel
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) {
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.secondary
                                                    )
                                                )
                                            } else {
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                    )
                                                )
                                            }
                                        )
                                )
                            }
                        }

                        Text(
                            text = levelDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BridgeStatusTile(
                                title = "Shizuku",
                                value = statusText,
                                dotColor = statusColor,
                                modifier = Modifier.weight(1f)
                            )
                            val wirelessLabel = when (wirelessConnectionState) {
                                is AdbConnectionState.Connected ->
                                    "Aktif (${wirelessConnectionState.port})"
                                is AdbConnectionState.Connecting -> "Menyambung…"
                                is AdbConnectionState.Error -> "Gagal"
                                AdbConnectionState.Disconnected -> "Siaga"
                            }
                            val wirelessColor = when (wirelessConnectionState) {
                                is AdbConnectionState.Connected -> MaterialTheme.colorScheme.primary
                                is AdbConnectionState.Connecting -> MaterialTheme.colorScheme.secondary
                                is AdbConnectionState.Error -> MaterialTheme.colorScheme.error
                                AdbConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            BridgeStatusTile(
                                title = "ADB Nirkabel",
                                value = wirelessLabel,
                                dotColor = wirelessColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Tile & Tombol Aktivasi Root (Level 3)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (rootActive) Color(0xFFF4B860).copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (rootActive) Color(0xFFF4B860).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Akses Root (Level 3)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = when {
                                                rootChecking -> "Meminta izin superuser (su)..."
                                                rootActive -> "Aktif • Fitur Root & Kernel Terbuka"
                                                else -> "Wajib aktivasi dulu untuk memakai fitur Root"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (rootActive) Color(0xFFF4B860) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (rootActive) {
                                        OutlinedButton(
                                            onClick = { RootAccessManager.deactivateRoot(rootContext) },
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Text("Matikan", fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Button(
                                            onClick = { rootScope.launch { RootAccessManager.activateRoot(rootContext) } },
                                            enabled = !rootChecking,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFF4B860),
                                                contentColor = Color(0xFF1A1204)
                                            )
                                        ) {
                                            Text(
                                                if (rootChecking) "Memeriksa..." else "Aktivasi Root",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                rootError?.let { errMsg ->
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        // Kontrol Shizuku (compact side-by-side when action needed)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!shizukuStatus.isReady) {
                                Button(
                                    onClick = if (shizukuStatus.isBinderAlive) {
                                        onRequestShizukuPermission
                                    } else {
                                        onOpenShizukuApp
                                    },
                                    enabled = !isExecuting,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("shizuku_primary_action")
                                ) {
                                    Text(
                                        when {
                                            !shizukuStatus.isInstalled -> "Pasang Shizuku"
                                            !shizukuStatus.isBinderAlive -> "Aktifkan Shizuku"
                                            else -> "Minta Izin"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenShizukuApp,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_shizuku_button")
                            ) {
                                Text(
                                    "Buka Shizuku",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))

                        // Kontrol Wireless Debugging
                        WirelessDebuggingControlSection(
                            isConnecting = isConnecting || wirelessConnectionState is AdbConnectionState.Connecting,
                            isConnected = wirelessActive,
                            onStartPairingFlow = onSendPairingNotification,
                            onStartAdbConnection = onStartAdbConnection,
                            isPaired = isPaired
                        )

                        FilledTonalButton(
                            onClick = onNavigateToWireless,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("open_wireless_debug_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiTethering,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Debug Nirkabel & Log mDNS",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (wirelessActive) {
                            OutlinedButton(
                                onClick = onDisconnectAdb,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("disconnect_wireless_adb_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LinkOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Putuskan Wireless ADB", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 4. Informasi Perangkat
            item {
                PrimeSectionTitle(
                    title = "Spesifikasi Perangkat",
                    accent = MaterialTheme.colorScheme.secondary
                )
            }

            item {
                DeviceInformationCard(
                    keyFingerprint = keyFingerprint?.takeIf { it.isNotBlank() }
                )
            }
        }
    }
}

@Composable
private fun QuickBentoCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    PrimeCard(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        accent = accent,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun BridgeStatusTile(
    title: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GamePrimeAnimatedBanner(
    isEngineReady: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "game_prime_banner")
    val sweep by transition.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "banner_sweep"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "banner_pulse"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "banner_wave"
    )

    val primaryAccent = if (isEngineReady) ApexEmeraldBright else NeonCyan
    val secondaryAccent = if (isEngineReady) NeonCyan else ApexEmerald

    Surface(
        modifier = modifier.height(78.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF071615),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    primaryAccent.copy(alpha = 0.25f + 0.3f * pulse),
                    secondaryAccent.copy(alpha = 0.18f),
                    primaryAccent.copy(alpha = 0.35f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Grid cyber halus
                val stepX = w / 10f
                val stepY = h / 4f
                for (i in 1 until 10) {
                    drawLine(
                        color = primaryAccent.copy(alpha = 0.06f),
                        start = Offset(i * stepX, 0f),
                        end = Offset(i * stepX, h),
                        strokeWidth = 1f
                    )
                }
                for (j in 1 until 4) {
                    drawLine(
                        color = primaryAccent.copy(alpha = 0.06f),
                        start = Offset(0f, j * stepY),
                        end = Offset(w, j * stepY),
                        strokeWidth = 1f
                    )
                }

                // Glow sudut kanan
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.22f * pulse),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.86f, h * 0.5f),
                        radius = h * 1.1f
                    ),
                    center = Offset(w * 0.86f, h * 0.5f),
                    radius = h * 1.1f
                )

                // Gelombang telemetri performa
                val wavePath = Path()
                val baseY = h * 0.66f
                val amp = h * 0.14f
                val segments = 40
                for (s in 0..segments) {
                    val t = s / segments.toFloat()
                    val x = w * t
                    val y = baseY - kotlin.math.sin(t * 10f + wavePhase) * amp * (0.4f + 0.6f * kotlin.math.sin(t * Math.PI.toFloat()))
                    if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            primaryAccent.copy(alpha = 0.75f),
                            secondaryAccent.copy(alpha = 0.85f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )

                // Radar sweep cahaya bergerak
                val sweepX = w * sweep
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryAccent.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        startX = sweepX - w * 0.18f,
                        endX = sweepX + w * 0.18f
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(primaryAccent.copy(alpha = pulse))
                        )
                        Text(
                            text = if (isEngineReady) "TURBO TELEMETRY • LIVE" else "PRIME CONSOLE • STANDBY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            ),
                            color = primaryAccent
                        )
                    }
                    Text(
                        text = "FPS Boost • Touch Zero-Lag • Thermal Guard",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp
                        ),
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = primaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f * pulse))
                ) {
                    Text(
                        text = "PRIME+",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = primaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}