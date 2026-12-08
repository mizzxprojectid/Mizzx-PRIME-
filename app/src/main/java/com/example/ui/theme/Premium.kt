package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────
// Lapisan visual Apex Emerald: latar atmosferik, kartu kaca
// slate dengan kilau aksen sudut, dan lencana heksagon MP.
// ─────────────────────────────────────────────────────────────

val PrimeGold = Color(0xFFF2CF7E)
val PrimeGoldDeep = Color(0xFFC4943A)
val PrimeOnGold = Color(0xFF281A00)

val ApexEmeraldBright = Color(0xFF4CF8BF)
val ApexEmeraldDeep = Color(0xFF07B981)
val ApexEmeraldDark = Color(0xFF06523B)

// Alias kompatibilitas
val PrimeRedLight = ApexEmeraldBright
val PrimeRedDeep = ApexEmeraldDeep
val PrimeRedDark = ApexEmeraldDark

val PrimeRedGradient = Brush.linearGradient(listOf(ApexEmeraldBright, ApexEmeraldDeep))
val PrimeCyanEmeraldGradient = Brush.linearGradient(listOf(ApexEmerald, NeonCyan))
val PrimeGoldGradient = Brush.linearGradient(listOf(PrimeGold, PrimeGoldDeep))

/**
 * Latar belakang atmosferik lembut: dua pendar radial emerald & cyan
 * di atas dasar slate gelap (atau pastel glacial pada mode terang).
 */
fun Modifier.apexBackdrop(darkTheme: Boolean): Modifier = this.drawWithCache {
    val base = if (darkTheme) PrimeBlack else LightBackground
    val glowPrimary = if (darkTheme) BackdropGlowEmerald else BackdropGlowEmeraldLight
    val glowSecondary = if (darkTheme) BackdropGlowCyan else BackdropGlowCyanLight
    val alphaPrimary = if (darkTheme) 0.58f else 0.72f
    val alphaSecondary = if (darkTheme) 0.44f else 0.55f

    val primaryBrush = Brush.radialGradient(
        colors = listOf(glowPrimary.copy(alpha = alphaPrimary), Color.Transparent),
        center = Offset(size.width * 0.14f, size.height * 0.04f),
        radius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
    )
    val secondaryBrush = Brush.radialGradient(
        colors = listOf(glowSecondary.copy(alpha = alphaSecondary), Color.Transparent),
        center = Offset(size.width * 0.92f, size.height * 0.34f),
        radius = (size.maxDimension * 0.56f).coerceAtLeast(1f)
    )

    onDrawBehind {
        drawRect(color = base)
        drawRect(brush = primaryBrush)
        drawRect(brush = secondaryBrush)
    }
}

/**
 * Permukaan kartu kaca-slate berlapis dengan kilau aksen radial
 * di sudut kiri-atas dan garis tepi gradien 1dp.
 */
fun Modifier.primeSurface(
    shape: Shape,
    top: Color,
    bottom: Color,
    edge: Color,
    accent: Color = Color.Transparent,
    showSubtleGrid: Boolean = false
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val bgBrush = Brush.verticalGradient(listOf(top, bottom))
        val hasAccent = accent != Color.Transparent
        val accentBrush = if (hasAccent) {
            Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.17f), Color.Transparent),
                center = Offset.Zero,
                radius = (size.maxDimension * 0.78f).coerceAtLeast(1f)
            )
        } else null
        val specularBrush = if (hasAccent) {
            Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.55f), Color.Transparent),
                startX = size.width * 0.08f,
                endX = size.width * 0.65f
            )
        } else null
        val specularStart = Offset(size.width * 0.08f, 1f)
        val specularEnd = Offset(size.width * 0.65f, 1f)
        val specularStroke = 1.5.dp.toPx()

        val dotColor = edge.copy(alpha = 0.06f)
        val dotDiameter = 2.dp.toPx()
        val dotPoints = if (showSubtleGrid && size.width > 0f && size.height > 0f) {
            val step = 28.dp.toPx()
            val list = ArrayList<Offset>()
            var x = step
            while (x < size.width) {
                var y = step
                while (y < size.height) {
                    list.add(Offset(x, y))
                    y += step
                }
                x += step
            }
            list
        } else {
            emptyList()
        }

        onDrawBehind {
            drawRect(brush = bgBrush)
            if (accentBrush != null && specularBrush != null) {
                drawRect(brush = accentBrush)
                // Kilau aksen tipis di sisi atas
                drawLine(
                    brush = specularBrush,
                    start = specularStart,
                    end = specularEnd,
                    strokeWidth = specularStroke
                )
            }
            if (dotPoints.isNotEmpty()) {
                drawPoints(
                    points = dotPoints,
                    pointMode = PointMode.Points,
                    color = dotColor,
                    strokeWidth = dotDiameter,
                    cap = StrokeCap.Round
                )
            }
        }
    }
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(
                if (accent != Color.Transparent) accent.copy(alpha = 0.30f) else edge.copy(alpha = 0.18f),
                edge.copy(alpha = 0.06f)
            )
        ),
        shape = shape
    )

/** Kartu utama Mizzx PRIME+ — adaptif untuk mode gelap dan terang. */
@Composable
fun PrimeCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = MaterialTheme.shapes.large,
    showSubtleGrid: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .primeSurface(
                shape = shape,
                top = cs.surfaceContainerHigh,
                bottom = cs.surface,
                edge = cs.onSurface,
                accent = accent,
                showSubtleGrid = showSubtleGrid
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

/** Header bagian dengan bilah aksen vertikal kecil untuk ritme visual yang rapi. */
@Composable
fun PrimeSectionTitle(
    title: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.35f))))
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

/** Lencana emas champagne untuk paket berbayar (STANDARD / PRO / VIP). */
@Composable
fun PrimeBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(PrimeGoldGradient)
            .padding(horizontal = 9.dp, vertical = 3.5.dp)
    ) {
        Text(
            text = text.uppercase(),
            color = PrimeOnGold,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

/** Ikon logo heksagon geometris "M" kecil selaras dengan splash & intro. */
@Composable
fun PrimeBrandMark(
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.45f
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val angle = (-90.0 + 60.0 * i) * PI / 180.0
                    val px = cx + r * cos(angle).toFloat()
                    val py = cy + r * sin(angle).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            val u = r / 4.2f
            val mPath = Path().apply {
                moveTo(cx - 1.75f * u, cy + 1.55f * u)
                lineTo(cx - 1.75f * u, cy - 1.55f * u)
                lineTo(cx, cy + 0.35f * u)
                lineTo(cx + 1.75f * u, cy - 1.55f * u)
                lineTo(cx + 1.75f * u, cy + 1.55f * u)
            }
            val fillBrush = Brush.linearGradient(
                listOf(primaryColor.copy(alpha = 0.24f), secondaryColor.copy(alpha = 0.14f))
            )
            val borderBrush = Brush.linearGradient(listOf(primaryColor, secondaryColor))
            val hexStroke = Stroke(width = size.minDimension * 0.068f, join = StrokeJoin.Round)
            val mStroke = Stroke(
                width = size.minDimension * 0.095f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            onDrawBehind {
                drawPath(path = hex, brush = fillBrush)
                drawPath(path = hex, brush = borderBrush, style = hexStroke)
                drawPath(path = mPath, color = primaryColor, style = mStroke)
            }
        }
    )
}
