package com.example.prime

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashBg = Color(0xFF060B10)
private val SplashTeal = Color(0xFF07B981)
private val SplashMint = Color(0xFF1EE6A3)
private val SplashIce = Color(0xFFECF4F8)
private val SplashRed = Color(0xFF38BDF8)

private fun trimInto(pm: PathMeasure, fraction: Float, out: Path) {
    out.reset()
    val clamped = fraction.coerceIn(0f, 1f)
    if (clamped > 0f) {
        pm.getSegment(0f, pm.length * clamped, out, true)
    }
}

/**
 * Animasi pembuka saat aplikasi dibuka: logo "MP" dalam lencana heksagon (~3 detik):
 * garis heksagon tergambar -> latar menyala -> huruf M & P tergambar ->
 * aksen cyan -> kilau menyapu -> fade out -> onFinished().
 */
@Composable
fun AppOpenSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pop = remember { Animatable(0.82f) }
    val hexDraw = remember { Animatable(0f) }
    val fill = remember { Animatable(0f) }
    val mDraw = remember { Animatable(0f) }
    val pDraw = remember { Animatable(0f) }
    val red = remember { Animatable(0f) }
    val shine = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }

    val loop = rememberInfiniteTransition(label = "loop")
    val glowState = loop.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glow"
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
            launch { hexDraw.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            launch { delay(300); fill.animateTo(1f, tween(700)) }
            launch { delay(600); mDraw.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
            launch { delay(950); pDraw.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { delay(1500); red.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
            launch { delay(1600); shine.animateTo(1f, tween(650)) }
        }
        delay(550)
        exit.animateTo(0f, tween(300))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // graphicsLayer harus di depan background supaya latar ikut memudar
            .graphicsLayer {
                alpha = exit.value
                val s = 1f + (1f - exit.value) * 0.08f
                scaleX = s; scaleY = s
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFinished() } // ketuk layar = lewati intro
            .background(SplashBg),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            Modifier
                .size(320.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .drawWithCache {
                    val k = size.minDimension / 512f
                    val ox = size.width / 2f - 256f * k
                    val oy = size.height / 2f - 256f * k
                    fun x(v: Float) = ox + v * k
                    fun y(v: Float) = oy + v * k
                    val center = Offset(size.width / 2f, size.height / 2f)

                    val hex = Path().apply {
                        moveTo(x(481.0f), y(256.0f))
                        lineTo(x(368.5f), y(450.9f))
                        lineTo(x(143.5f), y(450.9f))
                        lineTo(x(31.0f), y(256.0f))
                        lineTo(x(143.5f), y(61.1f))
                        lineTo(x(368.5f), y(61.1f))
                        close()
                    }
                    val hexIn = Path().apply {
                        moveTo(x(446.0f), y(256.0f))
                        lineTo(x(351.0f), y(420.5f))
                        lineTo(x(161.0f), y(420.5f))
                        lineTo(x(66.0f), y(256.0f))
                        lineTo(x(161.0f), y(91.5f))
                        lineTo(x(351.0f), y(91.5f))
                        close()
                    }
                    val mPath = Path().apply {
                        moveTo(x(120.7f), y(342.2f))
                        lineTo(x(141.4f), y(169.8f))
                        lineTo(x(189.6f), y(259.5f))
                        lineTo(x(259.3f), y(169.8f))
                        lineTo(x(238.6f), y(342.2f))
                    }
                    val pPath = Path().apply {
                        moveTo(x(287.9f), y(342.2f))
                        lineTo(x(308.6f), y(169.8f))
                        lineTo(x(364.9f), y(169.8f))
                        lineTo(x(388.1f), y(196.2f))
                        lineTo(x(381.6f), y(250.7f))
                        lineTo(x(352.0f), y(277.1f))
                        lineTo(x(295.7f), y(277.1f))
                    }

                    val hexPm = PathMeasure().apply { setPath(hex, false) }
                    val mPm = PathMeasure().apply { setPath(mPath, false) }
                    val pPm = PathMeasure().apply { setPath(pPath, false) }
                    val hexTrim = Path()
                    val mTrim = Path()
                    val pTrim = Path()

                    val glowRadius = (250f * k).coerceAtLeast(1f)
                    val glowBrush = Brush.radialGradient(
                        listOf(SplashMint, Color.Transparent),
                        center = center,
                        radius = glowRadius
                    )
                    val hexFillBrush = Brush.radialGradient(
                        listOf(Color(0xFF17405A), Color(0xFF0D1626)),
                        center = Offset(center.x, center.y - 20f * k),
                        radius = (300f * k).coerceAtLeast(1f)
                    )
                    val hexStrokeBrush = Brush.linearGradient(
                        listOf(SplashTeal, SplashMint),
                        start = Offset(x(60f), y(450f)),
                        end = Offset(x(450f), y(60f))
                    )
                    val pStrokeBrush = Brush.linearGradient(
                        listOf(SplashTeal, SplashMint),
                        start = Offset(x(270f), y(380f)),
                        end = Offset(x(420f), y(150f))
                    )

                    val hexInStroke = Stroke(width = 3f * k)
                    val hexStroke = Stroke(width = 12f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val letterStroke = Stroke(width = 38.7f * k, cap = StrokeCap.Butt, join = StrokeJoin.Bevel)
                    val accentStart = Offset(x(440.5f), y(326.2f))
                    val accentEnd = Offset(x(391.0f), y(412.0f))
                    val accentStrokeWidth = 14f * k

                    onDrawBehind {
                        val glowAlpha = 0.30f * glowState.value
                        drawCircle(
                            brush = glowBrush,
                            radius = glowRadius,
                            center = center,
                            alpha = glowAlpha
                        )

                        val fillVal = fill.value
                        if (fillVal > 0f) {
                            drawPath(hex, brush = hexFillBrush, alpha = fillVal)
                            drawPath(hexIn, color = SplashMint, alpha = 0.28f * fillVal, style = hexInStroke)
                        }

                        val hexVal = hexDraw.value
                        if (hexVal >= 1f) {
                            drawPath(hex, brush = hexStrokeBrush, style = hexStroke)
                        } else if (hexVal > 0f) {
                            trimInto(hexPm, hexVal, hexTrim)
                            drawPath(hexTrim, brush = hexStrokeBrush, style = hexStroke)
                        }

                        val mVal = mDraw.value
                        if (mVal >= 1f) {
                            drawPath(mPath, color = SplashIce, style = letterStroke)
                        } else if (mVal > 0f) {
                            trimInto(mPm, mVal, mTrim)
                            drawPath(mTrim, color = SplashIce, style = letterStroke)
                        }

                        val pVal = pDraw.value
                        if (pVal >= 1f) {
                            drawPath(pPath, brush = pStrokeBrush, style = letterStroke)
                        } else if (pVal > 0f) {
                            trimInto(pPm, pVal, pTrim)
                            drawPath(pTrim, brush = pStrokeBrush, style = letterStroke)
                        }

                        val redVal = red.value
                        if (redVal > 0f) {
                            drawLine(
                                color = SplashRed,
                                start = accentStart,
                                end = Offset(
                                    accentStart.x + (accentEnd.x - accentStart.x) * redVal,
                                    accentStart.y + (accentEnd.y - accentStart.y) * redVal
                                ),
                                strokeWidth = accentStrokeWidth
                            )
                        }

                        val shineVal = shine.value
                        if (shineVal > 0f && shineVal < 1f) {
                            val sx = x(60f + 390f * shineVal)
                            val band = Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.95f), Color.Transparent),
                                start = Offset(sx - 45f * k, y(180f)),
                                end = Offset(sx + 45f * k, y(340f))
                            )
                            drawPath(mPath, brush = band, style = letterStroke)
                            drawPath(pPath, brush = band, style = letterStroke)
                        }
                    }
                }
        )
    }
}
