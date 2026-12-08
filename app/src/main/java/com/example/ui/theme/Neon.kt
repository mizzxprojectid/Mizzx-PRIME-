package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cahaya neon di sekeliling komponen. Pakai HEMAT (1–2 elemen per layar,
 * mis. tombol PRIME & kartu yang aktif) supaya tetap bersih.
 *
 * Menggunakan lapisan halo ter-cache via [drawWithCache] tanpa `setShadowLayer`
 * agar tetap halus dan tidak memblokir RenderThread.
 *
 * Catatan: jangan taruh di dalam parent yang memakai clip / clipToBounds,
 * karena glow digambar di luar batas komponen.
 */
fun Modifier.neonGlow(
    color: Color = NeonRed,
    radius: Dp = 14.dp,
    alpha: Float = 0.45f,
    shape: Shape = RoundedCornerShape(14.dp)
): Modifier = this.drawWithCache {
    val radiusPx = radius.toPx()
    if (size.width <= 0f || size.height <= 0f || radiusPx <= 0f || alpha <= 0f) {
        return@drawWithCache onDrawBehind {}
    }

    val layers = floatArrayOf(1.0f, 0.62f, 0.30f)
    val weights = floatArrayOf(0.18f, 0.30f, 0.44f)
    val baseOutline = shape.createOutline(size, layoutDirection, this)

    if (baseOutline is Outline.Rounded) {
        val rr = baseOutline.roundRect
        val isUniform = rr.topLeftCornerRadius == rr.topRightCornerRadius &&
            rr.topLeftCornerRadius == rr.bottomLeftCornerRadius &&
            rr.topLeftCornerRadius == rr.bottomRightCornerRadius
        if (isUniform) {
            val baseRx = rr.topLeftCornerRadius.x
            val baseRy = rr.topLeftCornerRadius.y
            val cached = List(layers.size) { idx ->
                val spread = radiusPx * layers[idx]
                Triple(
                    Offset(-spread, -spread),
                    Size(size.width + spread * 2f, size.height + spread * 2f),
                    CornerRadius(baseRx + spread, baseRy + spread) to
                        color.copy(alpha = (alpha * weights[idx]).coerceIn(0f, 1f))
                )
            }
            return@drawWithCache onDrawBehind {
                for ((topLeft, layerSize, radiusAndColor) in cached) {
                    drawRoundRect(
                        color = radiusAndColor.second,
                        topLeft = topLeft,
                        size = layerSize,
                        cornerRadius = radiusAndColor.first
                    )
                }
            }
        }
    }

    val cachedOutlines = List(layers.size) { idx ->
        val spread = radiusPx * layers[idx]
        val expanded = Size(size.width + spread * 2f, size.height + spread * 2f)
        Triple(
            spread,
            shape.createOutline(expanded, layoutDirection, this),
            color.copy(alpha = (alpha * weights[idx]).coerceIn(0f, 1f))
        )
    }
    onDrawBehind {
        for ((spread, outline, layerColor) in cachedOutlines) {
            translate(left = -spread, top = -spread) {
                drawOutline(outline = outline, color = layerColor)
            }
        }
    }
}
