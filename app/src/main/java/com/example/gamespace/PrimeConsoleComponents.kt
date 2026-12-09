package com.example.gamespace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldOn
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ErrorDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PrimeCard
import com.example.ui.theme.PrimeGold
import com.example.ui.theme.PrimeOutline
import com.example.ui.theme.PrimeSurface
import com.example.ui.theme.PrimeSurfaceHigh
import com.example.ui.theme.PrimeSurfaceHighest
import com.example.ui.theme.PrimeSurfaceLow
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark

internal fun primeProfileAccent(profile: String): Color = when (profile) {
    "Hemat" -> NeonCyan
    "Turbo" -> NeonAmber
    else -> ApexEmerald
}

internal fun primeProfileOnAccent(profile: String): Color = when (profile) {
    "Hemat" -> Color(0xFF002436)
    "Turbo" -> Color(0xFF2B1900)
    else -> ApexEmeraldOn
}

internal fun primeProfileIcon(profile: String): ImageVector = when (profile) {
    "Hemat" -> Icons.Filled.BatterySaver
    "Turbo" -> Icons.Filled.Bolt
    else -> Icons.Filled.Tune
}

@Composable
internal fun primeSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = ApexEmeraldOn,
    checkedTrackColor = ApexEmerald,
    checkedBorderColor = ApexEmerald,
    uncheckedThumbColor = TextSecondaryDark,
    uncheckedTrackColor = PrimeSurfaceLow,
    uncheckedBorderColor = PrimeOutline
)

@Composable
internal fun primeSliderColors(accent: Color = ApexEmerald): SliderColors = SliderDefaults.colors(
    thumbColor = accent,
    activeTrackColor = accent,
    inactiveTrackColor = PrimeSurfaceHighest,
    activeTickColor = ApexEmeraldOn.copy(alpha = 0.55f),
    inactiveTickColor = TextSecondaryDark.copy(alpha = 0.35f)
)

@Composable
internal fun ProfileChip(
    profile: String,
    modifier: Modifier = Modifier,
    showIcon: Boolean = false
) {
    val accent = primeProfileAccent(profile)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showIcon) {
                Icon(
                    imageVector = primeProfileIcon(profile),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = profile.uppercase(),
                color = accent,
                fontFamily = MonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PrimeStatTile(
    value: String,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    isMonoValue: Boolean = true
) {
    PrimeCard(
        accent = accent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    fontFamily = if (isMonoValue) MonoFontFamily else DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    color = TextSecondaryDark,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun GameIcon(
    game: GameItem,
    size: Dp,
    accent: Color = ApexEmerald
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.22f), PrimeSurfaceHigh)
                )
            )
            .border(1.dp, accent.copy(alpha = 0.38f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (game.icon != null) {
            Image(
                bitmap = game.icon,
                contentDescription = game.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(shape)
            )
        } else {
            Text(
                text = game.name.take(1).uppercase(),
                color = accent,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.40f).sp
            )
        }
    }
}

@Composable
internal fun GameCard(
    game: GameItem,
    profile: String,
    pinned: Boolean,
    onPin: () -> Unit,
    onClick: () -> Unit
) {
    val accent = primeProfileAccent(profile)
    val shape = RoundedCornerShape(16.dp)
    PrimeCard(
        accent = if (pinned) PrimeGold else accent,
        shape = shape,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_prime_card_${game.pkg}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameIcon(game, 48.dp, accent = if (pinned) PrimeGold else accent)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = game.name,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ProfileChip(profile)
            }
            IconButton(
                onClick = onPin,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .testTag("game_prime_pin_${game.pkg}")
            ) {
                Icon(
                    imageVector = if (pinned) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (pinned) "Lepas favorit" else "Jadikan favorit",
                    tint = if (pinned) PrimeGold else TextSecondaryDark,
                    modifier = Modifier.size(19.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = ApexEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = ApexEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun OptionChipRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    accent: Color = ApexEmerald,
    onAccent: Color = ApexEmeraldOn,
    colorDots: Map<String, Color> = emptyMap()
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val sel = value == selected
            val dotColor = colorDots[value]
            Button(
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (sel) accent else PrimeSurfaceLow,
                    contentColor = if (sel) onAccent else TextPrimaryDark
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (sel) accent else PrimeOutline.copy(alpha = 0.65f)
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                if (dotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(
                                1.dp,
                                if (sel) onAccent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.4f),
                                CircleShape
                            )
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun ProfilePicker(
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PROFILES.keys.forEach { p ->
            val sel = p == selected
            val accent = primeProfileAccent(p)
            val onAccent = primeProfileOnAccent(p)
            val shape = RoundedCornerShape(12.dp)
            Surface(
                shape = shape,
                color = if (sel) accent.copy(alpha = 0.18f) else PrimeSurfaceLow,
                border = BorderStroke(
                    width = if (sel) 1.5.dp else 1.dp,
                    color = if (sel) accent else PrimeOutline.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .clickable { onSelect(p) }
                    .testTag("game_prime_profile_$p")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (sel) accent else accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = primeProfileIcon(p),
                                contentDescription = null,
                                tint = if (sel) onAccent else accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = p,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (sel) accent else TextPrimaryDark,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiveMonitorCard() {
    val samples by PrimeLive.samples.collectAsState()
    val hasData = samples.size >= 2
    PrimeCard(
        accent = NeonCyan,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_prime_live_monitor_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pemantauan langsung",
                        fontFamily = DisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (hasData) ApexEmerald.copy(alpha = 0.15f) else PrimeSurfaceHigh,
                    border = BorderStroke(
                        1.dp,
                        if (hasData) ApexEmerald.copy(alpha = 0.4f) else PrimeOutline.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (hasData) ApexEmerald else TextSecondaryDark)
                        )
                        Text(
                            text = if (hasData) "LIVE" else "SIAGA",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasData) ApexEmerald else TextSecondaryDark
                        )
                    }
                }
            }

            if (!hasData) {
                Text(
                    text = "Buka game lewat “Main sekarang” dengan overlay aktif untuk merekam grafik FPS dan suhu secara real-time.",
                    color = TextSecondaryDark,
                    fontSize = 12.sp
                )
            } else {
                val fpsVals = samples.map { it.fps.toFloat() }
                val tempVals = samples.map { it.tempC }
                val lastFps = samples.last().fps
                val lastTemp = samples.last().tempC
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniGraph(
                        title = "FPS",
                        value = if (lastFps > 0) "$lastFps FPS" else "--",
                        values = fpsVals,
                        minV = 0f,
                        maxV = (fpsVals.maxOrNull() ?: 60f).coerceAtLeast(60f),
                        color = ApexEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MiniGraph(
                        title = "Suhu baterai",
                        value = "%.1f°C".format(lastTemp),
                        values = tempVals,
                        minV = (tempVals.minOrNull() ?: 30f) - 1f,
                        maxV = (tempVals.maxOrNull() ?: 40f) + 1f,
                        color = if (lastTemp >= 42f) ErrorDark else NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (fpsVals.all { it == 0f }) {
                    Text(
                        text = "Tip: aktifkan Shizuku untuk pembacaan FPS game yang lebih akurat.",
                        color = TextSecondaryDark,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniGraph(
    title: String,
    value: String,
    values: List<Float>,
    minV: Float,
    maxV: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PrimeSurfaceLow.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = TextSecondaryDark, fontSize = 11.sp)
                Text(
                    text = value,
                    color = color,
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .drawWithCache {
                        val gridColor = PrimeOutline.copy(alpha = 0.45f)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        val strokeWidth = 2.4.dp.toPx()
                        val padY = 4.dp.toPx()
                        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)

                        val linePath = Path()
                        val fillPath = Path()
                        var lastPt = Offset.Zero

                        if (values.size >= 2 && size.width > 0f) {
                            val span = (maxV - minV).coerceAtLeast(1f)
                            val step = size.width / (values.size - 1)
                            values.forEachIndexed { i, v ->
                                val x = i * step
                                val norm = ((v - minV) / span).coerceIn(0f, 1f)
                                val y = padY + (1f - norm) * usableH
                                if (i == 0) {
                                    linePath.moveTo(x, y)
                                    fillPath.moveTo(x, size.height)
                                    fillPath.lineTo(x, y)
                                } else {
                                    linePath.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                                lastPt = Offset(x, y)
                            }
                            fillPath.lineTo(lastPt.x, size.height)
                            fillPath.close()
                        }

                        val fillBrush = Brush.verticalGradient(
                            colors = listOf(color.copy(alpha = 0.28f), Color.Transparent),
                            startY = padY,
                            endY = size.height
                        )
                        val strokeStyle = Stroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val dotOuterR = 4.5.dp.toPx()
                        val dotInnerR = 2.4.dp.toPx()

                        onDrawBehind {
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, size.height * 0.5f),
                                end = Offset(size.width, size.height * 0.5f),
                                strokeWidth = 1f,
                                pathEffect = dash
                            )
                            if (values.size >= 2) {
                                drawPath(fillPath, brush = fillBrush)
                                drawPath(linePath, color = color, style = strokeStyle)
                                drawCircle(color = color.copy(alpha = 0.30f), radius = dotOuterR, center = lastPt)
                                drawCircle(color = color, radius = dotInnerR, center = lastPt)
                            }
                        }
                    }
            )
        }
    }
}

private fun formatDuration(sec: Long): String =
    if (sec >= 3600) "${sec / 3600}j ${(sec % 3600) / 60}m" else "${sec / 60}m"

@Composable
internal fun WeeklyStatsRow(stats: WeeklyStats) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "7 hari terakhir",
            fontFamily = DisplayFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimaryDark
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimeStatTile(
                value = formatDuration(stats.totalSec),
                label = "Total main",
                icon = Icons.Filled.Timer,
                accent = ApexEmerald,
                modifier = Modifier.weight(1f)
            )
            PrimeStatTile(
                value = "${stats.sessions}",
                label = "Sesi",
                icon = Icons.Filled.SportsEsports,
                accent = NeonCyan,
                modifier = Modifier.weight(1f)
            )
            PrimeStatTile(
                value = stats.topGame ?: "—",
                label = "Terbanyak",
                icon = Icons.Filled.EmojiEvents,
                accent = PrimeGold,
                modifier = Modifier.weight(1.4f),
                isMonoValue = false
            )
        }
    }
}

@Composable
internal fun ConfigSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = ApexEmerald
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (checked) iconTint.copy(alpha = 0.14f) else PrimeSurfaceLow,
                    border = BorderStroke(
                        1.dp,
                        if (checked) iconTint.copy(alpha = 0.32f) else PrimeOutline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (checked) iconTint else TextSecondaryDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = label,
                    color = TextPrimaryDark,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = TextSecondaryDark,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = primeSwitchColors()
        )
    }
}

@Composable
internal fun OverlayLivePreviewBar(config: OverlayConfig) {
    val alpha = (config.opacityPercent / 100f).coerceIn(0.4f, 1f)
    val items = buildList {
        if (config.showFps) add("60 FPS" to ApexEmerald)
        if (config.showCpu) add("CPU 34%" to NeonCyan)
        if (config.showGpu) add("GPU 48%" to NeonCyan)
        if (config.showRam) add("RAM 3.2G" to TextPrimaryDark)
        if (config.showTemp) add("36.5°C" to NeonAmber)
        if (config.showBattery) add("84%" to ApexEmerald)
    }
    PrimeCard(
        accent = ApexEmerald,
        shape = RoundedCornerShape(16.dp),
        showSubtleGrid = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pratinjau HUD Overlay",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimaryDark
                )
                Text(
                    text = "${config.textSizeSp}sp • ${config.opacityPercent}%",
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    color = ApexEmerald
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0A1F2C), Color(0xFF0B2E26), Color(0xFF101D2A))
                        )
                    )
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PrimeSurface.copy(alpha = alpha),
                    border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(ApexEmerald)
                        )
                        if (items.isEmpty()) {
                            Text(
                                text = "Minimal (ikon tepi saja)",
                                fontFamily = MonoFontFamily,
                                fontSize = config.textSizeSp.sp,
                                color = TextSecondaryDark
                            )
                        } else {
                            items.forEachIndexed { idx, (label, tint) ->
                                Text(
                                    text = label,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = config.textSizeSp.sp,
                                    color = tint,
                                    maxLines = 1
                                )
                                if (idx < items.lastIndex) {
                                    Text(
                                        text = "•",
                                        fontSize = config.textSizeSp.sp,
                                        color = TextSecondaryDark.copy(alpha = 0.6f)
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
