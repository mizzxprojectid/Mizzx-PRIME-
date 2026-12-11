package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adb.ShellStreamEvent
import com.example.gamespace.OverlayShell
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

private data class DnsOption(
    val label: String,
    val host: String,
    val ip: String,
    val pingMs: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandardSuiteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cyanAccent = Color(0xFF38BDF8)
    val emeraldAccent = Color(0xFF1EE6A3)

    var statusBanner by remember { mutableStateOf("Siap • Pilih paket optimasi atau tes DNS tercepat.") }
    var isBusy by remember { mutableStateOf(false) }
    var dnsList by remember {
        mutableStateOf(
            listOf(
                DnsOption("Cloudflare", "one.one.one.one", "1.1.1.1"),
                DnsOption("Google DNS", "dns.google", "8.8.8.8"),
                DnsOption("AdGuard", "dns.adguard.com", "94.140.14.14"),
                DnsOption("Quad9", "dns.quad9.net", "9.9.9.9")
            )
        )
    }

    fun runStandardCommand(title: String, cmd: String) {
        if (isBusy) return
        isBusy = true
        statusBanner = "Menjalankan $title..."
        scope.launch {
            val sh = OverlayShell(context)
            try {
                sh.ensureRootChecked()
                if (!sh.isPrivileged()) {
                    statusBanner = "$title butuh Shizuku, ADB, atau Root (LV 1–3)."
                    return@launch
                }
                var exitCode = -1
                sh.runCommand(cmd).collect { ev ->
                    if (ev is ShellStreamEvent.Completed) exitCode = ev.exitCode
                }
                statusBanner = if (exitCode == 0) {
                    "✓ $title berhasil diterapkan (${sh.modeLabel()})."
                } else {
                    "$title selesai (exit=$exitCode)."
                }
            } finally {
                sh.dispose()
                isBusy = false
            }
        }
    }

    fun testAndPickFastestDns() {
        if (isBusy) return
        isBusy = true
        statusBanner = "Mengukur latensi DNS terbaik..."
        scope.launch {
            val measured = withContext(Dispatchers.IO) {
                dnsList.map { opt ->
                    val ms = runCatching {
                        val t0 = System.currentTimeMillis()
                        Socket().use { s ->
                            s.connect(InetSocketAddress(opt.ip, 53), 1200)
                        }
                        (System.currentTimeMillis() - t0).toInt().coerceAtLeast(1)
                    }.getOrNull()
                    opt.copy(pingMs = ms)
                }
            }
            dnsList = measured
            val fastest = measured.filter { it.pingMs != null }.minByOrNull { it.pingMs!! }
            if (fastest == null) {
                statusBanner = "Gagal mengukur DNS. Periksa koneksi internet Anda."
                isBusy = false
                return@launch
            }

            val sh = OverlayShell(context)
            try {
                sh.ensureRootChecked()
                if (!sh.isPrivileged()) {
                    statusBanner = "DNS tercepat: ${fastest.label} (${fastest.pingMs}ms). Aktifkan Shizuku/Root untuk memasang otomatis."
                } else {
                    val cmd = "settings put global private_dns_mode hostname; settings put global private_dns_specifier ${fastest.host}"
                    sh.runCommand(cmd).collect { }
                    statusBanner = "✓ DNS tercepat dipasang: ${fastest.label} (${fastest.pingMs}ms)"
                }
            } finally {
                sh.dispose()
                isBusy = false
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Standard Suite", fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cyanAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "KEY STANDARD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cyanAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = emeraldAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // 1. Paket Optimasi 1-Tap Eksklusif Standard
                item {
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = cyanAccent) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Paket Optimasi 1-Tap (Standard)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Profil siap pakai khusus pengguna Key Standard untuk stabilitas FPS, suhu, dan sentuhan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    runStandardCommand(
                                        "Paket Esports Kompetitif",
                                        "cmd power set-fixed-performance-mode-enabled true 2>/dev/null || true; " +
                                            "settings put global activity_manager_constants max_cached_processes=3; " +
                                            "settings put global window_animation_scale 0.5; " +
                                            "settings put global transition_animation_scale 0.5; " +
                                            "settings put global animator_duration_scale 0.5; " +
                                            "settings put global private_dns_mode hostname; " +
                                            "settings put global private_dns_specifier one.one.one.one"
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Esports Kompetitif (Perf + DNS 1.1.1.1)", fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = {
                                    runStandardCommand(
                                        "Paket Anti-Throttle Adem",
                                        "am kill-all; pm trim-caches 999G; " +
                                            "settings put system min_refresh_rate 60.0; " +
                                            "settings put system peak_refresh_rate 60.0; " +
                                            "settings put global window_animation_scale 0.0; " +
                                            "settings put global transition_animation_scale 0.0; " +
                                            "settings put global animator_duration_scale 0.0"
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Anti-Throttle Stabil (60Hz + Bersih RAM)", fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = {
                                    runStandardCommand(
                                        "Ultra Touch & Aim",
                                        "settings put system pointer_speed 6; " +
                                            "settings put secure long_press_timeout 150"
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Ultra Touch & Aim (Respon Geser Cepat)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 2. DNS Ping Tester & Auto-Pilih Tercepat
                item {
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = emeraldAccent) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Auto-Tes & Pilih DNS Tercepat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            dnsList.forEach { opt ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${opt.label} (${opt.ip})", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = opt.pingMs?.let { "${it} ms" } ?: "-- ms",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                        color = if (opt.pingMs != null && opt.pingMs < 80) emeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Button(
                                onClick = { testAndPickFastestDns() },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = emeraldAccent,
                                    contentColor = Color(0xFF041A12)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Tes & Pasang DNS Tercepat", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 3. Pembersih RAM & Reset Pengaturan
                item {
                    PrimeCard(modifier = Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.outline) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Utilitas & Reset",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                        am.runningAppProcesses?.forEach { proc ->
                                            val p = proc.pkgList?.firstOrNull() ?: return@forEach
                                            if (p != context.packageName) runCatching { am.killBackgroundProcesses(p) }
                                        }
                                        runStandardCommand("Bersihkan RAM & Cache", "am kill-all; pm trim-caches 999G")
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Bersih RAM", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runStandardCommand(
                                            "Reset Pengaturan Standard",
                                            "cmd power set-fixed-performance-mode-enabled false 2>/dev/null || true; " +
                                                "settings delete global activity_manager_constants; " +
                                                "settings delete system min_refresh_rate; settings delete system peak_refresh_rate; " +
                                                "settings put global window_animation_scale 1.0; " +
                                                "settings put global transition_animation_scale 1.0; " +
                                                "settings put global animator_duration_scale 1.0; " +
                                                "settings put system pointer_speed 0; " +
                                                "settings put secure long_press_timeout 400; " +
                                                "settings put global private_dns_mode off"
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
