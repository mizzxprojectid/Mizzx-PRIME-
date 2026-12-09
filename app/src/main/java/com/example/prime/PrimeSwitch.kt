package com.example.prime

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldBright
import com.example.ui.theme.ApexEmeraldDeep
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.neonGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tombol utama "GAME PRIME": satu ketukan dengan pendar emerald-cyan & animasi pegas.
 */
@Composable
fun PrimeSwitch(
    modifier: Modifier = Modifier,
    label: String = "Launch Engine",
    enabled: Boolean = true,
    onActivated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnActivated by rememberUpdatedState(onActivated)
    var on by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && (pressed || on)) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primeScale"
    )
    val shape = RoundedCornerShape(16.dp)

    fun activate() {
        if (!enabled || on) return
        on = true
        SoundFx.play("prime")
        scope.launch {
            delay(250)
            currentOnActivated()
            delay(600)
            on = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.52f)
            .neonGlow(
                color = if (enabled) ApexEmerald else Color.Gray,
                radius = if (on) 22.dp else if (enabled) 12.dp else 0.dp,
                alpha = if (on) 0.55f else if (enabled) 0.28f else 0f,
                shape = shape
            )
            .clip(shape)
            .background(
                when {
                    !enabled -> Brush.linearGradient(
                        listOf(Color(0xFF2B3532), Color(0xFF1E2624))
                    )
                    on -> Brush.linearGradient(listOf(ApexEmeraldBright, NeonCyan))
                    else -> Brush.linearGradient(
                        listOf(ApexEmerald, ApexEmeraldDeep, Color(0xFF0A8F99))
                    )
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null
            ) { activate() },
        contentAlignment = Alignment.Center
    ) {
        val contentColor = if (enabled) Color(0xFF002417) else Color(0xFFB5C4BE)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.alpha(if (on) 0.8f else 1f)
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (on) "STARTING…" else label.uppercase(),
                color = contentColor,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 2.2.sp,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
