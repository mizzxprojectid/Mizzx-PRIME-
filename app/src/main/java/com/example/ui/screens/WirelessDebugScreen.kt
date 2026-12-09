package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adb.AdbConnectionState
import com.example.adb.DiscoveredAdbService
import com.example.ui.PairingUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeCard

@Composable
fun WirelessDebugScreen(
    connectionState: AdbConnectionState,
    services: List<DiscoveredAdbService>,
    isDiscovering: Boolean,
    pairingState: PairingUiState,
    activity: List<String>,
    onBack: () -> Unit,
    onStartDiscovery: () -> Unit,
    onRestartDiscovery: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onSendPairingNotification: () -> Boolean,
    onPair: (host: String, port: Int, code: String) -> Unit,
    onDisconnect: () -> Unit,
    onClearActivity: () -> Unit,
    onClearPairingState: () -> Unit,
    isConnecting: Boolean = false,
    isPaired: Boolean = false,
    onStartAdbConnection: () -> Unit = {},
    onConnect: (host: String, port: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onStartDiscovery() }

    var showPairingSheet by rememberSaveable { mutableStateOf(false) }
    var pairHost by rememberSaveable { mutableStateOf("127.0.0.1") }
    var pairPort by rememberSaveable { mutableStateOf("") }
    var pairCode by rememberSaveable { mutableStateOf("") }

    var showManualConnectDialog by rememberSaveable { mutableStateOf(false) }
    var manualHost by rememberSaveable { mutableStateOf("127.0.0.1") }
    var manualPort by rememberSaveable { mutableStateOf("") }

    val latestPairingService = services.firstOrNull {
        it.serviceType == DiscoveredAdbService.ServiceKind.TLS_PAIRING
    }
    val latestConnectService = services.firstOrNull {
        it.serviceType == DiscoveredAdbService.ServiceKind.TLS_CONNECT
    }

    LaunchedEffect(latestPairingService?.host, latestPairingService?.port) {
        if (latestPairingService != null && pairPort.isBlank()) {
            pairHost = latestPairingService.host
            pairPort = latestPairingService.port.toString()
        }
    }

    LaunchedEffect(latestConnectService?.host, latestConnectService?.port) {
        if (latestConnectService != null && manualPort.isBlank()) {
            manualHost = latestConnectService.host
            manualPort = latestConnectService.port.toString()
        }
    }

    LaunchedEffect(pairingState) {
        if (pairingState is PairingUiState.Success) {
            pairCode = ""
            showPairingSheet = false
            onClearPairingState()
        }
    }

    val connected = connectionState is AdbConnectionState.Connected
    val statusTitle: String
    val statusDetail: String
    val statusColor = when (connectionState) {
        is AdbConnectionState.Connected -> MaterialTheme.colorScheme.primary
        is AdbConnectionState.Connecting -> MaterialTheme.colorScheme.tertiary
        is AdbConnectionState.Error -> MaterialTheme.colorScheme.error
        AdbConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    when (connectionState) {
        is AdbConnectionState.Connected -> {
            statusTitle = "Terhubung"
            val model = connectionState.deviceModel.ifBlank { "Perangkat Android" }
            val proto = if (connectionState.isTls) "TLS" else "TCP"
            statusDetail = "$model • ${connectionState.host}:${connectionState.port} • $proto"
        }
        is AdbConnectionState.Connecting -> {
            statusTitle = "Menghubungkan…"
            statusDetail = "${connectionState.host}:${connectionState.port}"
        }
        is AdbConnectionState.Error -> {
            statusTitle = "Gagal terhubung"
            statusDetail = connectionState.message
        }
        AdbConnectionState.Disconnected -> {
            statusTitle = "Belum terhubung"
            statusDetail = "Gunakan tombol Pairing lalu Start, atau pilih layanan mDNS di bawah."
        }
    }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("wireless_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                        Text(
                            text = "Debug Nirkabel",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onOpenDeveloperSettings,
                        modifier = Modifier.testTag("wireless_open_dev_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeveloperMode,
                            contentDescription = "Buka Opsi Developer"
                        )
                    }
                }
            }

            // Status koneksi
            item {
                PrimeCard(
                    modifier = Modifier.fillMaxWidth(),
                    accent = statusColor
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = statusDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Kontrol cepat + manual pairing/connect
            item {
                PrimeCard(
                    modifier = Modifier.fillMaxWidth(),
                    accent = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WirelessDebuggingControlSection(
                            isConnecting = isConnecting || connectionState is AdbConnectionState.Connecting,
                            isConnected = connected,
                            onStartPairingFlow = { onSendPairingNotification() },
                            onStartAdbConnection = onStartAdbConnection,
                            isPaired = isPaired
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    latestPairingService?.let {
                                        pairHost = it.host
                                        pairPort = it.port.toString()
                                    }
                                    onClearPairingState()
                                    showPairingSheet = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("wireless_manual_pair_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Pairing Kode",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    latestConnectService?.let {
                                        manualHost = it.host
                                        manualPort = it.port.toString()
                                    }
                                    showManualConnectDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("wireless_manual_connect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lan,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "IP:Port Manual",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (connected) {
                            OutlinedButton(
                                onClick = onDisconnect,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("wireless_disconnect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LinkOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Putuskan sesi", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Layanan mDNS Terdeteksi
            item {
                PrimeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wireless_mdns_card"),
                    accent = MaterialTheme.colorScheme.tertiary
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Radar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Layanan mDNS Terdeteksi",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isDiscovering) "Memindai jaringan lokal…" else "Pemindaian berhenti",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isDiscovering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                IconButton(
                                    onClick = onRestartDiscovery,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("wireless_restart_mdns_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Pindai ulang mDNS"
                                    )
                                }
                            }
                        }

                        if (services.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada port Debug Nirkabel terdeteksi. Aktifkan Debug Nirkabel di Opsi Developer lalu ketuk muat ulang.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                services.forEach { svc ->
                                    val isPairing = svc.serviceType == DiscoveredAdbService.ServiceKind.TLS_PAIRING
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = if (isPairing) "Port Pairing (TLS)" else "Port Koneksi (TLS)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPairing) MaterialTheme.colorScheme.tertiary
                                                    else MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "${svc.host}:${svc.port}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (svc.serviceName.isNotBlank()) {
                                                    Text(
                                                        text = svc.serviceName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    if (isPairing) {
                                                        pairHost = svc.host
                                                        pairPort = svc.port.toString()
                                                        onClearPairingState()
                                                        showPairingSheet = true
                                                    } else {
                                                        onConnect(svc.host, svc.port)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("mdns_service_action_${svc.port}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isPairing) Icons.Filled.Key else Icons.Filled.Link,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isPairing) "Pairing" else "Sambung")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Log Aktivitas Debug Nirkabel
            item {
                PrimeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wireless_activity_log_card"),
                    accent = MaterialTheme.colorScheme.outline
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Log Aktivitas (${activity.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = onClearActivity,
                                enabled = activity.isNotEmpty(),
                                modifier = Modifier.testTag("wireless_clear_activity_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Bersihkan")
                            }
                        }

                        if (activity.isEmpty()) {
                            Text(
                                text = "Belum ada catatan aktivitas mDNS atau koneksi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    activity.takeLast(30).reversed().forEach { entry ->
                                        Text(
                                            text = entry,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface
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

    if (showPairingSheet) {
        WirelessPairingSheet(
            pairHost = pairHost,
            pairPort = pairPort,
            pairCode = pairCode,
            pairingState = pairingState,
            onPairHostChange = { pairHost = it },
            onPairPortChange = { pairPort = it },
            onPairCodeChange = { pairCode = it },
            onPairSubmit = {
                val parsedPort = pairPort.trim().toIntOrNull()
                if (parsedPort != null && parsedPort in 1..65535 && pairCode.trim().length >= 6) {
                    onPair(pairHost.trim().ifEmpty { "127.0.0.1" }, parsedPort, pairCode.trim())
                }
            },
            onDismiss = {
                showPairingSheet = false
                onClearPairingState()
            }
        )
    }

    if (showManualConnectDialog) {
        val parsedPort = manualPort.trim().toIntOrNull()
        val canSubmit = manualHost.isNotBlank() && parsedPort != null && parsedPort in 1..65535
        AlertDialog(
            onDismissRequest = { showManualConnectDialog = false },
            icon = { Icon(Icons.Filled.Lan, contentDescription = null) },
            title = { Text("Sambung Manual (IP:Port)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Masukkan alamat IP & port Debug Nirkabel dari Opsi Developer (perangkat harus sudah dipasangkan).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = manualHost,
                        onValueChange = { manualHost = it },
                        label = { Text("Host / IP") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_connect_host_input")
                    )
                    OutlinedTextField(
                        value = manualPort,
                        onValueChange = { manualPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_connect_port_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = canSubmit,
                    onClick = {
                        if (parsedPort != null) {
                            showManualConnectDialog = false
                            onConnect(manualHost.trim(), parsedPort)
                        }
                    },
                    modifier = Modifier.testTag("confirm_manual_connect_button")
                ) {
                    Text("Sambung")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualConnectDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
