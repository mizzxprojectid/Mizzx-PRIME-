package com.example.stats

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cloud.CloudUiState
import com.example.cloud.GoogleSignInButton
import com.example.cloud.UserInfoProfile
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrimeCard
import java.text.NumberFormat
import java.util.Locale

/**
 * Kartu info pengguna & total pengguna Mizzx PRIME+ real-time dari Firebase Firestore.
 * Dapat langsung dibaca tanpa perlu masuk dengan akun Google.
 */
@Composable
fun UserStatsCard(
    isSignedIn: Boolean = false,
    globalCountState: CloudUiState<Long> = CloudUiState.Loading,
    userProfileState: CloudUiState<UserInfoProfile?> = CloudUiState.Success(null),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showOptionalRegister by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    val localAppVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0"
    }
    val localDeviceName = remember {
        val brand = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        when {
            brand.isEmpty() && model.isEmpty() -> "Perangkat Android"
            model.startsWith(brand, ignoreCase = true) -> model.replaceFirstChar { it.uppercase() }
            else -> "${brand.replaceFirstChar { it.uppercase() }} $model".trim()
        }
    }
    val primaryAbi = remember {
        Build.SUPPORTED_ABIS.firstOrNull()?.takeIf { it.isNotBlank() } ?: "arm64"
    }
    val androidRelease = remember {
        Build.VERSION.RELEASE?.takeIf { it.isNotBlank() } ?: "-"
    }

    val isLive = globalCountState is CloudUiState.Success
    val statusBadgeLabel = when (globalCountState) {
        is CloudUiState.Success -> "LIVE"
        CloudUiState.Loading -> "MEMUAT"
        is CloudUiState.Error -> "OFFLINE"
    }
    val profile = (userProfileState as? CloudUiState.Success)?.data

    PrimeCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_stats_card"),
        accent = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Total pengguna komunitas dari Firebase (langsung tampil tanpa login)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PENGGUNA MIZZX PRIME+",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        when (globalCountState) {
                            CloudUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Memuat…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is CloudUiState.Success -> {
                                val formatted = NumberFormat
                                    .getInstance(Locale.forLanguageTag("id-ID"))
                                    .format(globalCountState.data)
                                Text(
                                    text = formatted,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("user_stats_total_count")
                                )
                            }
                            is CloudUiState.Error -> {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                    }
                ) {
                    Text(
                        text = statusBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Panel info pengguna / perangkat (selalu tampil tanpa login)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_info_details_box")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isSignedIn && profile != null) {
                                Icons.Filled.Person
                            } else {
                                Icons.Filled.Smartphone
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val title = if (isSignedIn && profile != null) {
                                profile.displayName?.takeIf { it.isNotBlank() } ?: localDeviceName
                            } else {
                                localDeviceName
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val versionLabel = profile?.appVersion?.takeIf { it.isNotBlank() }
                                ?: localAppVersion
                            val sdkLabel = profile?.sdk?.takeIf { it > 0 } ?: Build.VERSION.SDK_INT
                            Text(
                                text = "v$versionLabel • Android $androidRelease (SDK $sdkLabel)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSignedIn) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "TERCATAT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserInfoMetaItem(label = "ARSITEKTUR", value = primaryAbi)
                        UserInfoMetaItem(
                            label = if (isSignedIn && !profile?.userId.isNullOrBlank()) "USER ID" else "AKSES",
                            value = if (isSignedIn && !profile?.userId.isNullOrBlank()) {
                                profile!!.userId.take(10)
                            } else {
                                "Tanpa Login"
                            },
                            alignEnd = true
                        )
                    }
                }
            }

            // Keterangan ringkas
            Text(
                text = when (globalCountState) {
                    is CloudUiState.Error ->
                        "Tidak dapat terhubung ke Firebase saat ini (${globalCountState.message})."
                    else ->
                        "Jumlah pengguna komunitas & info perangkat tampil langsung tanpa login Google."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Opsi tersembunyi (hanya jika pengguna ingin ikut menambah +1 ke counter)
            if (!isSignedIn) {
                TextButton(
                    onClick = { showOptionalRegister = !showOptionalRegister },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("toggle_optional_register_button")
                ) {
                    Text(
                        text = "Ikut tercatat di counter (+1) • Opsional",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showOptionalRegister) {
                            Icons.Filled.ExpandLess
                        } else {
                            Icons.Filled.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = showOptionalRegister) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Melihat info pengguna tidak butuh login. Login Google hanya dipakai bila ingin menambahkan perangkat ini ke total pengguna Firebase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GoogleSignInButton(
                            onAuthSuccess = {
                                signInError = null
                                showOptionalRegister = false
                            },
                            onAuthError = { msg -> signInError = msg }
                        )
                        if (!signInError.isNullOrBlank()) {
                            Text(
                                text = signInError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun UserInfoMetaItem(
    label: String,
    value: String,
    alignEnd: Boolean = false
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
