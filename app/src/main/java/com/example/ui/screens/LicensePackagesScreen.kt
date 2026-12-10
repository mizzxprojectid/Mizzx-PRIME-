package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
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

/** Daftar paket lisensi Mizzx PRIME+. Ubah deskripsi, fitur, atau tautan order di sini. */
data class LicensePackageOption(
    val tier: LicenseTier,
    val title: String,
    val badge: String,
    val letter: String,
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
        description = "Membuka menu Modul & Skrip beserta seluruh fitur dasar Free untuk kebutuhan harian.",
        features = listOf(
            "Semua fitur Free (Home, Fitur, Shell, Atur)",
            "Akses penuh menu Modul & Skrip",
            "Import & jalankan plugin atau skrip kustom"
        ),
        orderUrl = LicenseConfig.ORDER_WHATSAPP_URL
    ),
    LicensePackageOption(
        tier = LicenseTier.PRO,
        title = "Paket Pro",
        badge = "ALL ACCESS",
        letter = "P",
        description = "Akses penuh ke seluruh fitur Mizzx PRIME+, termasuk Game Optimizer & Boost tanpa batasan.",
        features = listOf(
            "Semua fitur Free & Standard",
            "Akses penuh Game Optimizer & Boost",
            "Prioritas update & dukungan penuh"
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
    Column(modifier = modifier.fillMaxSize()) {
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
                    text = "Mizzx PRIME+ • Standard & Pro",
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
            items(licensePackageOptions) { pkg ->
                val isHighlighted = highlightTier == pkg.tier.name
                val isCurrent = currentTier == pkg.tier
                LicensePackageCard(
                    pkg = pkg,
                    isHighlighted = isHighlighted,
                    isCurrent = isCurrent,
                    onOrder = { openPackageOrderUrl(context, pkg.orderUrl) }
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

@Composable
private fun LicensePackageCard(
    pkg: LicensePackageOption,
    isHighlighted: Boolean,
    isCurrent: Boolean,
    onOrder: () -> Unit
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
                        text = pkg.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

            Button(
                onClick = onOrder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isCurrent) "Perpanjang ${pkg.title}" else "Order ${pkg.title}",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
