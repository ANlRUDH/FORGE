package com.attan.forge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated reference pose silhouette guide used BOTH on the Photo Studio pose cards
 * AND as a crisp translucent alignment outline directly over the live CameraX viewfinder!
 */
@Composable
fun PoseGuideCanvas(
    poseId: String,
    subShot: String,
    outlineColor: Color = Color(0xFFCEFF3E),
    outlineOnly: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    var phase by remember(poseId, subShot) { mutableFloatStateOf(0f) }
    LaunchedEffect(poseId, subShot) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + dt / 2.8f) % 1f
                }
                lastNs = ns
            }
        }
    }
    val breath = 0.5f - 0.5f * cos(phase * 2f * PI).toFloat()

    Canvas(modifier = modifier) {
        val box = minOf(size.width, size.height) * 0.94f
        val left = (size.width - box) * 0.5f
        val top = (size.height - box) * 0.5f
        val stroke = if (outlineOnly) Stroke(width = 3.dpToPx(this), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))) else null
        val fillCol = outlineColor.copy(alpha = if (outlineOnly) 0.0f else 0.16f)
        val lineCol = outlineColor.copy(alpha = if (outlineOnly) 0.85f else 0.95f)

        fun p(nx: Float, ny: Float): Offset = Offset(left + nx * box, top + ny * box)

        fun drawLimb(a: Offset, b: Offset, wDp: Float, highlight: Boolean = false) {
            val col = if (highlight) outlineColor else lineCol
            if (!outlineOnly) {
                drawLine(col.copy(alpha = 0.25f), a, b, strokeWidth = wDp.dpToPx(this) * 1.45f, cap = StrokeCap.Round)
            }
            drawLine(
                col, a, b,
                strokeWidth = if (outlineOnly) 3.dpToPx(this) else wDp.dpToPx(this),
                cap = StrokeCap.Round,
                pathEffect = if (outlineOnly) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null,
            )
        }

        val chestLift = breath * 0.008f
        when (poseId) {
            "front_relaxed" -> {
                drawCircle(fillCol, box * 0.068f, p(0.50f, 0.13f))
                drawCircle(lineCol, box * 0.068f, p(0.50f, 0.13f), style = Stroke(3.dpToPx(this)))
                val torso = Path().apply {
                    moveTo(p(0.36f, 0.23f - chestLift).x, p(0.36f, 0.23f - chestLift).y)
                    lineTo(p(0.64f, 0.23f - chestLift).x, p(0.64f, 0.23f - chestLift).y)
                    lineTo(p(0.59f, 0.50f).x, p(0.59f, 0.50f).y)
                    lineTo(p(0.41f, 0.50f).x, p(0.41f, 0.50f).y)
                    close()
                }
                if (!outlineOnly) drawPath(torso, fillCol)
                drawPath(torso, lineCol, style = stroke ?: Stroke(2.6.dpToPx(this), join = StrokeJoin.Round))
                // Arms hanging naturally at sides
                drawLimb(p(0.35f, 0.25f - chestLift), p(0.31f, 0.54f), 6.5f)
                drawLimb(p(0.65f, 0.25f - chestLift), p(0.69f, 0.54f), 6.5f)
                // Legs shoulder-width
                drawLimb(p(0.43f, 0.51f), p(0.42f, 0.89f), 8f)
                drawLimb(p(0.57f, 0.51f), p(0.58f, 0.89f), 8f)
                // Neutral core cue dot
                drawCircle(outlineColor.copy(alpha = 0.65f), 4.dpToPx(this), p(0.50f, 0.42f))
            }

            "side_relaxed" -> {
                val dir = if (subShot.equals("Left", ignoreCase = true)) -1f else 1f
                fun px(x: Float, y: Float) = p(0.50f + (x - 0.50f) * dir, y)
                drawCircle(fillCol, box * 0.068f, px(0.51f, 0.13f))
                drawCircle(lineCol, box * 0.068f, px(0.51f, 0.13f), style = Stroke(3.dpToPx(this)))
                drawCircle(outlineColor, 3.dpToPx(this), px(0.555f, 0.125f)) // facing direction cue
                val torso = Path().apply {
                    moveTo(px(0.45f, 0.23f - chestLift).x, px(0.45f, 0.23f - chestLift).y)
                    lineTo(px(0.57f, 0.24f - chestLift).x, px(0.57f, 0.24f - chestLift).y)
                    quadraticTo(px(0.59f, 0.39f).x, px(0.59f, 0.39f).y, px(0.55f, 0.50f).x, px(0.55f, 0.50f).y)
                    lineTo(px(0.45f, 0.50f).x, px(0.45f, 0.50f).y)
                    close()
                }
                if (!outlineOnly) drawPath(torso, fillCol)
                drawPath(torso, lineCol, style = stroke ?: Stroke(2.6.dpToPx(this), join = StrokeJoin.Round))
                drawLimb(px(0.50f, 0.26f), px(0.50f, 0.54f), 6.5f)
                drawLimb(px(0.50f, 0.51f), px(0.51f, 0.89f), 8.5f)
                // 90° turn arrow
                drawLine(outlineColor, px(0.59f, 0.13f), px(0.70f, 0.13f), strokeWidth = 2.dpToPx(this), cap = StrokeCap.Round)
            }

            "back_relaxed" -> {
                drawCircle(fillCol, box * 0.068f, p(0.50f, 0.13f))
                drawCircle(lineCol, box * 0.068f, p(0.50f, 0.13f), style = Stroke(3.dpToPx(this)))
                val torso = Path().apply {
                    moveTo(p(0.35f, 0.23f).x, p(0.35f, 0.23f).y)
                    lineTo(p(0.65f, 0.23f).x, p(0.65f, 0.23f).y)
                    lineTo(p(0.58f, 0.50f).x, p(0.58f, 0.50f).y)
                    lineTo(p(0.42f, 0.50f).x, p(0.42f, 0.50f).y)
                    close()
                }
                if (!outlineOnly) drawPath(torso, fillCol)
                drawPath(torso, lineCol, style = stroke ?: Stroke(2.6.dpToPx(this), join = StrokeJoin.Round))
                // Spine center line cue (back view!)
                drawLine(outlineColor.copy(alpha = 0.55f), p(0.50f, 0.24f), p(0.50f, 0.49f), 1.8.dpToPx(this), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                // Arms slightly flared off torso
                drawLimb(p(0.34f, 0.25f), p(0.28f, 0.54f), 6.5f)
                drawLimb(p(0.66f, 0.25f), p(0.72f, 0.54f), 6.5f)
                drawLimb(p(0.43f, 0.51f), p(0.42f, 0.89f), 8f)
                drawLimb(p(0.57f, 0.51f), p(0.58f, 0.89f), 8f)
            }

            "front_double_bicep" -> {
                val flex = 0.025f * breath
                drawCircle(fillCol, box * 0.068f, p(0.50f, 0.14f))
                drawCircle(lineCol, box * 0.068f, p(0.50f, 0.14f), style = Stroke(3.dpToPx(this)))
                val torso = Path().apply {
                    moveTo(p(0.36f, 0.24f).x, p(0.36f, 0.24f).y)
                    lineTo(p(0.64f, 0.24f).x, p(0.64f, 0.24f).y)
                    lineTo(p(0.58f, 0.52f).x, p(0.58f, 0.52f).y)
                    lineTo(p(0.42f, 0.52f).x, p(0.42f, 0.52f).y)
                    close()
                }
                if (!outlineOnly) drawPath(torso, fillCol)
                drawPath(torso, lineCol, style = stroke ?: Stroke(2.6.dpToPx(this), join = StrokeJoin.Round))
                // Elbows at shoulder height, forearms bent ~90°, wrists cupped INWARD!
                drawLimb(p(0.35f, 0.26f), p(0.19f, 0.26f - flex * 0.3f), 7f, highlight = true)
                drawLimb(p(0.19f, 0.26f), p(0.24f + flex * 0.5f, 0.10f), 6.5f, highlight = true)
                drawLimb(p(0.65f, 0.26f), p(0.81f, 0.26f - flex * 0.3f), 7f, highlight = true)
                drawLimb(p(0.81f, 0.26f), p(0.76f - flex * 0.5f, 0.10f), 6.5f, highlight = true)
                // Cupped fists with inward rotation arcs!
                drawCircle(outlineColor, 5.5.dpToPx(this), p(0.26f, 0.10f))
                drawCircle(outlineColor, 5.5.dpToPx(this), p(0.74f, 0.10f))
                drawArc(outlineColor, -60f, 120f, false, p(0.18f, 0.05f), Size(box * 0.14f, box * 0.12f), style = Stroke(2.dpToPx(this), cap = StrokeCap.Round))
                drawArc(outlineColor, 120f, 120f, false, p(0.68f, 0.05f), Size(box * 0.14f, box * 0.12f), style = Stroke(2.dpToPx(this), cap = StrokeCap.Round))
                drawLimb(p(0.43f, 0.53f), p(0.41f, 0.89f), 8f)
                drawLimb(p(0.57f, 0.53f), p(0.59f, 0.89f), 8f)
            }

            "side_chest" -> {
                val flex = 0.02f * breath
                drawCircle(fillCol, box * 0.068f, p(0.49f, 0.13f))
                drawCircle(lineCol, box * 0.068f, p(0.49f, 0.13f), style = Stroke(3.dpToPx(this)))
                drawCircle(outlineColor, 3.dpToPx(this), p(0.535f, 0.125f))
                val torso = Path().apply {
                    moveTo(p(0.42f, 0.23f - chestLift).x, p(0.42f, 0.23f - chestLift).y)
                    lineTo(p(0.57f, 0.24f - chestLift).x, p(0.57f, 0.24f - chestLift).y)
                    lineTo(p(0.55f, 0.50f).x, p(0.55f, 0.50f).y)
                    lineTo(p(0.43f, 0.50f).x, p(0.43f, 0.50f).y)
                    close()
                }
                if (!outlineOnly) drawPath(torso, fillCol)
                drawPath(torso, lineCol, style = stroke ?: Stroke(2.6.dpToPx(this), join = StrokeJoin.Round))
                // Front arm pinned tight to ribcage bent 90° flexing bicep/tricep/forearm!
                drawLimb(p(0.49f, 0.26f), p(0.49f, 0.42f), 8f, highlight = true)
                drawLimb(p(0.49f, 0.42f), p(0.67f, 0.40f - flex), 7f, highlight = true)
                drawCircle(outlineColor, 5.5.dpToPx(this), p(0.69f, 0.39f - flex))
                drawLimb(p(0.49f, 0.51f), p(0.50f, 0.89f), 8.5f)
            }

            else -> { // "forearm_closeup" (Pronated vs Neutral!)
                val isNeutral = subShot.equals("Neutral", ignoreCase = true)
                val rot = sin(phase * 2f * PI).toFloat() * 0.03f
                // Zoomed giant elbow + forearm across chest + clenched fist!
                drawLimb(p(0.24f, 0.22f), p(0.28f, 0.62f), 14f)
                drawLimb(p(0.28f, 0.62f), p(0.74f, 0.54f + rot), 16f, highlight = true)
                drawRoundRect(
                    color = outlineColor.copy(alpha = if (outlineOnly) 0.2f else 0.7f),
                    topLeft = p(0.70f, if (isNeutral) 0.44f else 0.48f),
                    size = Size(box * 0.14f, if (isNeutral) box * 0.16f else box * 0.11f),
                    cornerRadius = CornerRadius(12f),
                )
                drawRoundRect(
                    color = outlineColor,
                    topLeft = p(0.70f, if (isNeutral) 0.44f else 0.48f),
                    size = Size(box * 0.14f, if (isNeutral) box * 0.16f else box * 0.11f),
                    cornerRadius = CornerRadius(12f),
                    style = Stroke(2.5.dpToPx(this)),
                )
                // Thumb cue dot (top for neutral, side/down for pronated!)
                val thumbPos = if (isNeutral) p(0.77f, 0.41f) else p(0.77f, 0.62f)
                drawCircle(outlineColor, 5.dpToPx(this), thumbPos)
                // Rotation arc cue
                drawArc(
                    outlineColor,
                    startAngle = if (isNeutral) -110f else 20f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = p(0.46f, 0.36f),
                    size = Size(box * 0.18f, box * 0.24f),
                    style = Stroke(2.4.dpToPx(this), cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun Float.dpToPx(scope: DrawScope): Float = this * scope.density
private fun Int.dpToPx(scope: DrawScope): Float = this.toFloat() * scope.density
private fun Double.dpToPx(scope: DrawScope): Float = this.toFloat() * scope.density
