package com.example.ui.screens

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
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.license.LicenseConfig

/** Daftar produk digital Mizzx. Ubah di sini jika ada produk baru / harga berubah. */
data class DigitalProduct(
    val name: String,
    val badge: String,
    val description: String,
    val price: String,
    val originalPrice: String,
    val url: String,
    val category: ProductCategory = ProductCategory.MODULE
)

enum class ProductCategory(val label: String) {
    ALL("Semua"),
    PRO("Key Pro"),
    STANDARD("Key Standard"),
    MODULE("Module VVIP")
}

const val STORE_URL = "https://lynk.id/mizzxnextgen"

val licenseKeyProducts = listOf(
    DigitalProduct(
        name = "Key PRO • Permanent",
        badge = "BEST",
        description = "Semua fitur Standard + Pro Tools penuh (HyperBoost Ultra, ART Compiler, Freezer, Touch Pro, DNS, Thermal Guard & Terminal).",
        price = "Rp 50.000",
        originalPrice = "Rp 150.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.PRO
    ),
    DigitalProduct(
        name = "Key PRO • 1 Tahun",
        badge = "PRO 1TH",
        description = "Akses penuh semua fitur Pro Tools & Unlimited Energy selama 365 hari + prioritas update.",
        price = "Rp 40.000",
        originalPrice = "Rp 99.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.PRO
    ),
    DigitalProduct(
        name = "Key PRO • 1 Bulan",
        badge = "PRO 30H",
        description = "Akses penuh semua fitur Pro Tools & Unlimited Energy selama 30 hari.",
        price = "Rp 20.000",
        originalPrice = "Rp 49.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.PRO
    ),
    DigitalProduct(
        name = "Key PRO • Trial 7 Hari",
        badge = "PRO 7H",
        description = "Coba semua fitur Pro Tools & Unlimited Energy selama 7 hari.",
        price = "Rp 8.000",
        originalPrice = "Rp 15.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.PRO
    ),
    DigitalProduct(
        name = "Key STANDARD • Permanent",
        badge = "STD LIFE",
        description = "Energi Unlimited bebas iklan, Game Turbo, Sensi X+Y, Smart DPI, Tekstur Ringan & Crosshair Custom selamanya.",
        price = "Rp 35.000",
        originalPrice = "Rp 90.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.STANDARD
    ),
    DigitalProduct(
        name = "Key STANDARD • 1 Tahun",
        badge = "STD 1TH",
        description = "Energi Unlimited bebas iklan + fitur utama Game Space selama 365 hari.",
        price = "Rp 25.000",
        originalPrice = "Rp 60.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.STANDARD
    ),
    DigitalProduct(
        name = "Key STANDARD • 1 Bulan",
        badge = "STD 30H",
        description = "Energi Unlimited bebas iklan + Game Turbo, Sensi X+Y, Smart DPI & Crosshair Custom 30 hari.",
        price = "Rp 10.000",
        originalPrice = "Rp 25.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.STANDARD
    ),
    DigitalProduct(
        name = "Key STANDARD • Trial 7 Hari",
        badge = "STD 7H",
        description = "Coba Unlimited Energy bebas iklan + fitur utama Game Space selama 7 hari.",
        price = "Rp 5.000",
        originalPrice = "Rp 10.000",
        url = LicenseConfig.ORDER_WHATSAPP_URL,
        category = ProductCategory.STANDARD
    )
)

val digitalProducts = listOf(
    DigitalProduct(
        name = "Module VVIP 1 BULAN",
        badge = "1 BULAN",
        description = "Full Tutorial Dan Dapat 80+ Module Dan Update Gratis, Wajib Punya Akun Telegram",
        price = "IDR 20,000",
        originalPrice = "IDR 99,000",
        url = "https://lynk.id/mizzxnextgen/LRl32ZO",
        category = ProductCategory.MODULE
    ),
    DigitalProduct(
        name = "Module VVIP 1 TAHUN",
        badge = "1 TAHUN",
        description = "Full Tutorial Dan Dapat 85+ Module Dan Update Gratis, Wajib Punya Akun Telegram",
        price = "IDR 40,000",
        originalPrice = "IDR 199,000",
        url = "https://lynk.id/mizzxnextgen/xaGDQmZ",
        category = ProductCategory.MODULE
    ),
    DigitalProduct(
        name = "Module VVIP PERMANENT",
        badge = "PERMANENT",
        description = "Full Tutorial Dan Dapat 100+ Module Dan Update Gratis, Wajib Punya Akun Telegram",
        price = "IDR 50,000",
        originalPrice = "IDR 499,000",
        url = "https://lynk.id/mizzxnextgen/NLzYy8m",
        category = ProductCategory.MODULE
    )
)

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(ProductCategory.ALL) }
    val allItems = remember { licenseKeyProducts + digitalProducts }
    val visibleItems = remember(selectedCategory) {
        if (selectedCategory == ProductCategory.ALL) allItems
        else allItems.filter { it.category == selectedCategory }
    }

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
                        text = "Lisensi & Produk",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Key Standard, Key Pro & Mizzx PROJECT VVIP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleItems) { product ->
                    ProductCard(
                        product = product,
                        onOrderWa = { openUrl(context, product.url) },
                        onOpenStore = { openUrl(context, STORE_URL) }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { openUrl(context, LicenseConfig.ORDER_WHATSAPP_URL) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Order Key via WA", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { openUrl(context, STORE_URL) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Etalase Lynk", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: DigitalProduct,
    onOrderWa: () -> Unit,
    onOpenStore: () -> Unit
) {
    val isPro = product.category == ProductCategory.PRO
    val isKey = product.category == ProductCategory.PRO || product.category == ProductCategory.STANDARD
    val borderColor = if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isKey) {
                            Icon(
                                Icons.Filled.VpnKey,
                                contentDescription = null,
                                tint = if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = "V",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = product.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = borderColor
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = product.price,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = product.originalPrice,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (isKey) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onOrderWa, modifier = Modifier.weight(1.2f)) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Order WhatsApp", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onOpenStore, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lynk", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Button(onClick = onOrderWa, modifier = Modifier.fillMaxWidth()) {
                    Text("Langganan sekarang", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}