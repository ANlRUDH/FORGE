package com.attan.forge.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Subtle, AMOLED-safe animated waving country flag tint rendered behind the app UI
 * when `ThemeMode.WORLD_FLAG` is selected.
 */
@Composable
fun WavingFlagBackground(
    color1: Color,
    color2: Color,
    color3: Color,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "world_flag_wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase",
    )

    Canvas(modifier = modifier) {
        drawRect(Color(0xFF040507))
        val w = size.width
        val h = size.height
        val bandH = h / 3f
        val amp = 34f
        val steps = 16

        fun waveBand(topY: Float, bottomY: Float, tint: Color, alpha: Float, offset: Float) {
            val path = Path()
            path.moveTo(0f, topY)
            for (i in 0..steps) {
                val x = w * (i.toFloat() / steps)
                val dy = sin(phase + offset + i * 0.42f) * amp
                path.lineTo(x, topY + dy)
            }
            for (i in steps downTo 0) {
                val x = w * (i.toFloat() / steps)
                val dy = sin(phase + offset + 0.9f + i * 0.42f) * amp
                path.lineTo(x, bottomY + dy)
            }
            path.close()
            drawPath(path, color = tint.copy(alpha = alpha))
        }

        // Overlapping silky flag bands
        waveBand(-amp * 2f, bandH + amp, color1, 0.24f, 0f)
        waveBand(bandH - amp * 0.6f, bandH * 2f + amp * 0.8f, color2, 0.14f, 1.4f)
        waveBand(bandH * 2f - amp, h + amp * 2f, color3, 0.24f, 2.8f)

        // Subtle traveling cloth-ripple sheen
        val shimmerX = ((phase / (2f * PI).toFloat()) * (w * 1.4f)) - w * 0.2f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.055f), Color.Transparent),
                start = Offset(shimmerX - 240f, 0f),
                end = Offset(shimmerX + 240f, h * 0.6f),
            )
        )
        // Soft OLED top/bottom vignette so chrome stays sharp and legible
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.42f),
                0.35f to Color.Transparent,
                0.78f to Color.Black.copy(alpha = 0.28f),
                1f to Color.Black.copy(alpha = 0.72f),
            )
        )
    }
}

/**
 * Compact animated mini waving flag badge for today's World Radio card.
 */
@Composable
fun MiniWavingFlag(
    color1: Color,
    color2: Color,
    color3: Color,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "mini_flag_wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "mini_wave",
    )

    Canvas(modifier = modifier.clip(RoundedCornerShape(8.dp))) {
        val w = size.width
        val h = size.height
        val bandH = h / 3f
        val amp = 2.6f
        val steps = 10

        fun strip(y0: Float, y1: Float, col: Color, off: Float) {
            val p = Path()
            p.moveTo(0f, y0)
            for (i in 0..steps) {
                val x = w * i / steps
                p.lineTo(x, y0 + sin(phase + off + i * 0.65f) * amp)
            }
            for (i in steps downTo 0) {
                val x = w * i / steps
                p.lineTo(x, y1 + sin(phase + off + i * 0.65f) * amp)
            }
            p.close()
            drawPath(p, col)
        }

        drawRect(color2)
        strip(-amp, bandH + 1f, color1, 0f)
        strip(bandH, bandH * 2f + 1f, color2, 0.7f)
        strip(bandH * 2f, h + amp, color3, 1.4f)

        // Tiny cloth fold highlight
        val sheen = ((sin(phase) + 1f) * 0.5f) * w
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = 0.24f),
                1f to Color.Transparent,
                startX = sheen - w * 0.35f,
                endX = sheen + w * 0.35f,
            )
        )
    }
}
