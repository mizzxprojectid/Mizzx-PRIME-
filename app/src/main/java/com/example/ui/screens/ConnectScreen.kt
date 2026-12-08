package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adb.AdbConnectionState
import com.example.prime.PrimeIntroActivity
import com.example.prime.PrimeSwitch
import com.example.prime.SoundFx
import com.example.shizuku.ShizukuStatus
import com.example.ui.theme.PrimeCard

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
    onStartAdbConnection: () -> Unit = {},
    keyFingerprint: String? = null,
    onDisconnectAdb: () -> Unit = {},
    onSendPairingNotification: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val statusText = when {
        !shizukuStatus.isInstalled -> "Shizuku belum terpasang"
        !shizukuStatus.isBinderAlive -> "Layanan belum berjalan"
        !shizukuStatus.hasPermission -> "Izin aplikasi diperlukan"
        else -> "Siap menjalankan shell"
    }
    val statusColor = when {
        shizukuStatus.isReady -> MaterialTheme.colorScheme.primary
        !shizukuStatus.isInstalled -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    val shizukuActive = shizukuStatus.isReady
    val wirelessActive = wirelessConnectionState is AdbConnectionState.Connected
    val connectionLevel = (if (shizukuActive) 1 else 0) + (if (wirelessActive) 1 else 0)
    val levelTitle = when (connectionLevel) {
        2 -> "Level 2 • Dual Engine (Maksimal)"
        1 -> "Level 1 • Aktif (${if (shizukuActive) "Shizuku" else "Debug Nirkabel"})"
        else -> "Level 0 • Belum Terhubung"
    }
    val levelDesc = when (connectionLevel) {
        2 -> "Shizuku dan Debug Nirkabel aktif bersamaan. Jalur shell & optimasi berada di level maksimal."
        1 -> "Satu jalur aktif dan siap menjalankan shell. Aktifkan keduanya untuk mencapai Level 2."
        else -> "Aktifkan Shizuku atau Debug Nirkabel untuk membuka fitur shell, animasi, dan resolusi pixel."
    }
    val levelColor = when (connectionLevel) {
        2 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.tertiary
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. GAME PRIME Card di paling atas
            item {
                PrimeCard(
                    modifier = Modifier.fillMaxWidth(),
                    accent = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "GAME PRIME",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Kelola game terdeteksi & performa hardware",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val context = LocalContext.current
                        LaunchedEffect(Unit) { SoundFx.init(context.applicationContext) }

                        PrimeSwitch(
                            onActivated = {
                                context.startActivity(
                                    Intent(context, PrimeIntroActivity::class.java),
                                    android.app.ActivityOptions.makeCustomAnimation(
                                        context, android.R.anim.fade_in, android.R.anim.fade_out
                                    ).toBundle()
                                )
                            }
                        )
                    }
                }
            }

            // 2. Level Koneksi Gabungan (Shizuku + Wireless Debugging)
            item {
                PrimeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shizuku_status_card"),
                    accent = MaterialTheme.colorScheme.tertiary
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
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "LV $connectionLevel / 2",
                                        color = levelColor,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                        LinearProgressIndicator(
                            progress = { connectionLevel / 2f },
                            modifier = Modifier.fillMaxWidth(),
                            color = levelColor
                        )

                        Text(
                            text = levelDesc,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "Shizuku",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (shizukuActive) "Aktif (${shizukuStatus.privilegeLabel})" else statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "Debug Nirkabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val wirelessLabel = when (wirelessConnectionState) {
                                        is AdbConnectionState.Connected ->
                                            "Terhubung (${wirelessConnectionState.port})"
                                        is AdbConnectionState.Connecting -> "Menghubungkan…"
                                        is AdbConnectionState.Error -> "Gagal terhubung"
                                        AdbConnectionState.Disconnected -> "Belum terhubung"
                                    }
                                    Text(
                                        text = wirelessLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when (wirelessConnectionState) {
                                            is AdbConnectionState.Connected -> MaterialTheme.colorScheme.primary
                                            is AdbConnectionState.Connecting -> MaterialTheme.colorScheme.tertiary
                                            is AdbConnectionState.Error -> MaterialTheme.colorScheme.error
                                            AdbConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Kontrol Shizuku
                        if (!shizukuStatus.isReady) {
                            Button(
                                onClick = if (shizukuStatus.isBinderAlive) {
                                    onRequestShizukuPermission
                                } else {
                                    onOpenShizukuApp
                                },
                                enabled = !isExecuting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("shizuku_primary_action")
                            ) {
                                Text(
                                    when {
                                        !shizukuStatus.isInstalled -> "Buka aplikasi Shizuku"
                                        !shizukuStatus.isBinderAlive -> "Aktifkan Shizuku"
                                        else -> "Minta izin Shizuku"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenShizukuApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("open_shizuku_button")
                        ) {
                            Text("Buka Shizuku", fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        // Kontrol Wireless Debugging
                        WirelessDebuggingControlSection(
                            isConnecting = isConnecting || wirelessConnectionState is AdbConnectionState.Connecting,
                            isConnected = wirelessActive,
                            onStartPairingFlow = onSendPairingNotification,
                            onStartAdbConnection = onStartAdbConnection
                        )

                        OutlinedButton(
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
                                text = "Buka Debug Nirkabel & Log mDNS",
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

            // 3. Akses Cepat
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimeCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToScripts)
                            .minimumInteractiveComponentSize()
                            .testTag("quick_access_scripts_card"),
                        accent = MaterialTheme.colorScheme.primary
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Module & Skrip",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$scriptsCount tersimpan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    PrimeCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToFeature)
                            .minimumInteractiveComponentSize()
                            .testTag("quick_access_feature_card"),
                        accent = MaterialTheme.colorScheme.tertiary
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Fitur Pro",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "FF Sensi, DNS & FPS",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Informasi Perangkat
            item {
                DeviceInformationCard(
                    keyFingerprint = keyFingerprint?.takeIf { it.isNotBlank() }
                )
            }
        }
    }
}
