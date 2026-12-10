package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.license.LicenseConfig
import com.example.license.LicenseTier

/** Daftar paket lisensi Mizzx PRIME+. Ubah harga, deskripsi, fitur, atau tautan order di sini. */
data class LicensePackageOption(
    val tier: LicenseTier,
    val title: String,
    val badge: String,
    val letter: String,
    val priceHeadline: String,
    val prices: List<Pair<String, String>>,
    val description: String,
    val features: List<String>,
    val orderUrl: String
)

val licensePackageOptions = listOf(
    LicensePackageOption(
        tier = LicenseTier.STANDARD,
        title = "Paket Standard",
        badge = "STANDARD",
        letter = "S",
        priceHeadline = "Mulai Rp 5.000",
        prices = listOf(
            "7 Hari" to "Rp 5.000",
            "1 Bulan" to "Rp 10.000",
            "1 Tahun" to "Rp 25.000",
            "Permanent" to "Rp 35.000"
        ),
        description = "Energi Unlimited bebas iklan + fitur utama Game Space, Smart Switch DPI, Tekstur Ringan & Crosshair Custom.",
        features = listOf(
            "Semua fitur Free (Game Space, Sensi X+Y, Thermal Guard)",
            "Energi Unlimited bebas iklan & tanpa cooldown",
            "Tekstur & Mode Ringan + Smart Switch DPI otomatis",
            "Crosshair Custom penuh (5 bentuk, 6 warna, ukuran & offset)"
        ),
        orderUrl = LicenseConfig.ORDER_WHATSAPP_URL
    ),
    LicensePackageOption(
        tier = LicenseTier.PRO,
        title = "Paket Pro",
        badge = "ALL ACCESS",
        letter = "P",
        priceHeadline = "Mulai Rp 8.000",
        prices = listOf(
            "7 Hari" to "Rp 8.000",
            "1 Bulan" to "Rp 20.000",
            "1 Tahun" to "Rp 40.000",
            "Permanent" to "Rp 50.000"
        ),
        description = "Akses penuh seluruh fitur Mizzx PRIME+ termasuk semua Pro Tools di Dashboard & Overlay tanpa batasan.",
        features = listOf(
            "Semua fitur Free & Standard (Unlimited Energy)",
            "Pro Tools: HyperBoost Ultra, ART Speed, Touch Pro & Freezer",
            "Network DNS Stabilizer, Lock Hz & Perf & Skala Animasi",
            "Menu samping Pro di Game Overlay + prioritas update"
        ),
        orderUrl = LicenseConfig.ORDER_WHATSAPP_URL
    )
)

private fun openPackageOrderUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
fun LicensePackagesScreen(
    currentTier: LicenseTier,
    highlightTier: String? = null,
    onBack: () -> Unit,
    onManageKeyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Paket Lisensi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mizzx PRIME+ • Free, Standard & Pro",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    FreeTierSummaryCard()
                }

                items(licensePackageOptions) { pkg ->
                    val isHighlighted = highlightTier == pkg.tier.name || (highlightTier == null && pkg.tier == LicenseTier.PRO)
                    val isCurrent = currentTier == pkg.tier
                    LicensePackageCard(
                        pkg = pkg,
                        isHighlighted = isHighlighted,
                        isCurrent = isCurrent,
                        onOrder = { openPackageOrderUrl(context, pkg.orderUrl) },
                        onOpenStore = { openPackageOrderUrl(context, STORE_URL) }
                    )
                }

                item {
                    OutlinedButton(
                        onClick = onManageKeyClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VpnKey,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("  Sudah punya key? Masukkan Key", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeTierSummaryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Paket Free (Gratis)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Rp 0",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = "10 Energi (isi ulang +1 via iklan, cooldown 1 menit) • Sensi X+Y • Thermal Guard • Crosshair dasar (Titik & Plus).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LicensePackageCard(
    pkg: LicensePackageOption,
    isHighlighted: Boolean,
    isCurrent: Boolean,
    onOrder: () -> Unit,
    onOpenStore: () -> Unit
) {
    val accent = if (pkg.tier == LicenseTier.PRO || isHighlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val borderWidth = if (isHighlighted) 2.dp else 1.2.dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(borderWidth, accent),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = pkg.letter,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = accent
                        )
                        Text(
                            text = pkg.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = pkg.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isCurrent) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "AKTIF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (isHighlighted) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "DIREKOMENDASIKAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = pkg.priceHeadline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    Text(
                        text = pkg.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pkg.prices.forEach { (dur, price) ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = dur,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = price,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pkg.features.forEach { feature ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOrder,
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isCurrent) "Perpanjang" else "Order ${pkg.title}",
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onOpenStore,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lynk", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}