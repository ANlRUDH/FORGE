package com.attan.forge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.data.model.AnimType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 60/90fps Biomechanical Studio Animator covering all 46 movements in Attan's plan!
 * Renders articulated capsule limbs with depth dimming, active muscle glow, synced gym equipment,
 * trajectory guide arrows, phase/breathing pills, speed chips (0.5x/1x/1.5x), and frame scrubbing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseAnimationStage(
    animType: AnimType,
    accentColor: Color = ForgeTheme.colors.lime,
    height: Dp = 232.dp,
    showControls: Boolean = true,
    compactMode: Boolean = false,
    cardioInclinePct: Float = 5f,
    cardioIsJog: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var playing by remember(animType) { mutableStateOf(true) }
    var speed by remember(animType) { mutableFloatStateOf(1f) }
    var phase by remember(animType) { mutableFloatStateOf(0f) } // 0f..1f continuous loop

    // Frame-rate independent animation driven by Choreographer (silky 90Hz on Pixel 4!)
    LaunchedEffect(animType, playing, speed) {
        if (!playing) return@LaunchedEffect
        var lastNs = 0L
        val cycleSec = when (animType) {
            AnimType.PLANK -> 4.0f
            AnimType.CARDIO_WALK_JOG, AnimType.CARDIO_ELLIPTICAL, AnimType.CARDIO_BIKE -> if (cardioIsJog) 0.78f else 1.25f
            AnimType.DEADLIFT, AnimType.ROMANIAN_DEADLIFT, AnimType.GOBLET_SQUAT -> 3.0f
            AnimType.CALF_RAISE, AnimType.WRIST_CURL, AnimType.STRAP_PRONATION -> 2.6f
            AnimType.STRETCH_BACK, AnimType.STRETCH_BICEP, AnimType.STRETCH_SHOULDER,
            AnimType.STRETCH_HAMSTRING, AnimType.STRETCH_CHEST, AnimType.STRETCH_TRICEP,
            AnimType.STRETCH_HIP_FLEXOR, AnimType.STRETCH_QUAD, AnimType.STRETCH_CALF -> 3.8f
            else -> 2.5f
        }
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + (dt * speed) / cycleSec) % 1f
                }
                lastNs = ns
            }
        }
    }

    // Smooth triangle-eased rep factor e in 0..1 (0 = bottom/start, 1 = peak contraction)
    val repFactor = smoothRepWave(phase)
    val isContracting = phase < 0.48f
    val phaseLabel = phaseLabelFor(animType, phase, repFactor, cardioIsJog)
    val breathLabel = breathLabelFor(animType, isContracting)

    val stageBgTop = if (ForgeTheme.colors.isDark) Color(0xFF10131B) else Color(0xFFE9EDF5)
    val stageBgBottom = if (ForgeTheme.colors.isDark) Color(0xFF0B0D12) else Color(0xFFDFE5F0)
    val gridColor = if (ForgeTheme.colors.isDark) Color(0xFF1E2433) else Color(0xFFCBD3E2)
    val isDark = ForgeTheme.colors.isDark

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compactMode) 16.dp else 22.dp))
            .background(Brush.verticalGradient(listOf(stageBgTop, stageBgBottom)))
            .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(if (compactMode) 16.dp else 22.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Ambient studio spotlight matching split accent color
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = size.minDimension * 0.68f,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = size.minDimension * 0.68f,
                )

                // Subtle studio floor perspective line & ticks
                val boxSize = minOf(size.width, size.height) * 1.06f
                val boxLeft = (size.width - boxSize) * 0.5f
                val boxTop = (size.height - boxSize) * 0.5f
                val floorY = (boxTop + boxSize * 0.86f).coerceAtMost(size.height - 6.dp.toPx())
                drawLine(gridColor, Offset(size.width * 0.06f, floorY), Offset(size.width * 0.94f, floorY), 1.5.dp.toPx())
                for (i in 0..8) {
                    val tx = size.width * (0.10f + i * 0.10f)
                    drawLine(gridColor.copy(alpha = 0.45f), Offset(tx, floorY), Offset(tx - 6.dp.toPx(), floorY + 7.dp.toPx()), 1.dp.toPx())
                }

                // Draw the articulated athlete + gym equipment in a TRUE square coordinate frame
                // so proportions stay 100% undistorted on short warmup cards, cardio banners, AND tall sheets!
                val ctx = StudioContext(
                    scope = this,
                    accent = accentColor,
                    secondary = Color(0xFF38BDF8),
                    skinNear = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                    skinFar = Color(0xFF64748B),
                    equip = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                    equipDark = if (isDark) Color(0xFF334155) else Color(0xFF94A3B8),
                    bench = if (isDark) Color(0xFF283044) else Color(0xFF64748B),
                    platePrimary = accentColor.copy(alpha = 0.85f),
                    plateSecondary = Color(0xFF3B82F6),
                    boxLeft = boxLeft,
                    boxTop = boxTop,
                    boxSize = boxSize,
                    canvasW = size.width,
                    canvasH = size.height,
                    floorY = floorY,
                    t = repFactor,
                    rawPhase = phase,
                )
                drawExerciseScene(ctx, animType, cardioInclinePct, cardioIsJog)
            }

            // Top-left Phase & Breathing Pill
            if (!compactMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ForgeTheme.colors.background.copy(alpha = 0.78f))
                        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isContracting) accentColor else ForgeTheme.colors.pullCyan)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        phaseLabel,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForgeTheme.colors.textPrimary,
                    )
                }

                // Top-right Breathing Cue Pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ForgeTheme.colors.background.copy(alpha = 0.78f))
                        .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        breathLabel,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = ForgeTheme.colors.textSecondary,
                    )
                }
            }
        }

        if (showControls) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Play / Pause circle
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape)
                        .clickable { playing = !playing },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                // Frame scrubber slider (sleek custom slim track!)
                Slider(
                    value = phase,
                    onValueChange = {
                        playing = false
                        phase = it
                    },
                    modifier = Modifier.weight(1f).height(26.dp),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                                .border(2.dp, ForgeTheme.colors.background, CircleShape)
                        )
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            modifier = Modifier.height(4.dp),
                            drawStopIndicator = null,
                            thumbTrackGapSize = 2.dp,
                            colors = SliderDefaults.colors(
                                activeTrackColor = accentColor,
                                inactiveTrackColor = ForgeTheme.colors.surfaceHighlight,
                            ),
                        )
                    },
                )
                Spacer(Modifier.width(8.dp))
                // Speed pills
                listOf(0.5f to "0.5×", 1f to "1×", 1.5f to "1.5×").forEach { (spd, lbl) ->
                    val sel = speed == spd
                    Box(
                        modifier = Modifier
                            .padding(start = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) accentColor else ForgeTheme.colors.surfaceElevated)
                            .clickable {
                                speed = spd
                                playing = true
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(
                            lbl,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun smoothRepWave(phase: Float): Float {
    // Dwell slightly at bottom & top so beginners clearly see the start & peak squeeze!
    val wave = 0.5f - 0.5f * cos(phase * 2f * PI).toFloat()
    return wave * wave * (3f - 2f * wave) // smoothstep polish
}

private fun phaseLabelFor(type: AnimType, phase: Float, rep: Float, cardioIsJog: Boolean): String = when (type) {
    AnimType.PLANK -> "HOLD · BRACE"
    AnimType.CARDIO_WALK_JOG -> if (cardioIsJog) "JOG STRIDE" else "BRISK WALK"
    AnimType.CARDIO_BIKE -> "ZONE 2 SPIN"
    AnimType.CARDIO_ELLIPTICAL -> "GLIDE"
    AnimType.STRETCH_BACK, AnimType.STRETCH_BICEP, AnimType.STRETCH_SHOULDER,
    AnimType.STRETCH_HAMSTRING, AnimType.STRETCH_CHEST, AnimType.STRETCH_TRICEP,
    AnimType.STRETCH_HIP_FLEXOR, AnimType.STRETCH_QUAD, AnimType.STRETCH_CALF -> "HOLD & BREATHE"
    else -> when {
        rep > 0.88f -> "SQUEEZE"
        rep < 0.12f -> "STRETCH / SETUP"
        phase < 0.5f -> "LIFT / DRIVE"
        else -> "CONTROL LOWER"
    }
}

private fun breathLabelFor(type: AnimType, contracting: Boolean): String = when (type) {
    AnimType.PLANK -> "STEADY BREATH"
    AnimType.CARDIO_WALK_JOG, AnimType.CARDIO_BIKE, AnimType.CARDIO_ELLIPTICAL -> "RHYTHMIC"
    AnimType.STRETCH_BACK, AnimType.STRETCH_BICEP, AnimType.STRETCH_SHOULDER,
    AnimType.STRETCH_HAMSTRING, AnimType.STRETCH_CHEST, AnimType.STRETCH_TRICEP,
    AnimType.STRETCH_HIP_FLEXOR, AnimType.STRETCH_QUAD, AnimType.STRETCH_CALF -> "EXHALE DEEP"
    else -> if (contracting) "EXHALE ↑" else "INHALE ↓"
}

private class StudioContext(
    val scope: DrawScope,
    val accent: Color,
    val secondary: Color,
    val skinNear: Color,
    val skinFar: Color,
    val equip: Color,
    val equipDark: Color,
    val bench: Color,
    val platePrimary: Color,
    val plateSecondary: Color,
    val boxLeft: Float,
    val boxTop: Float,
    val boxSize: Float,
    val canvasW: Float,
    val canvasH: Float,
    val floorY: Float,
    val t: Float, // 0..1 eased rep wave
    val rawPhase: Float,
) {
    // Square virtual viewport coords: NEVER stretches horizontally on wide cards!
    val w: Float get() = boxSize
    val h: Float get() = boxSize
    private val scaleFactor: Float get() = (boxSize / (215f * scope.density)).coerceIn(0.45f, 1.35f)
    fun pt(nx: Float, ny: Float): Offset = Offset(boxLeft + boxSize * nx, boxTop + boxSize * ny)
    fun lerp(a: Float, b: Float, f: Float = t): Float = a + (b - a) * f
    fun lerpPt(a: Offset, b: Offset, f: Float = t): Offset = Offset(lerp(a.x, b.x, f), lerp(a.y, b.y, f))
    fun px(dpUnit: Float): Float = dpUnit * scope.density * scaleFactor

    fun footOnFloor(ankle: Offset, dir: Float = 1f, color: Color = skinNear) {
        // Athletic sneaker planted squarely ON floorY (never sinks below!)
        val heelX = ankle.x - px(5f) * dir
        val toeX = ankle.x + px(15f) * dir
        val left = minOf(heelX, toeX)
        val soleY = floorY - px(5.5f)
        scope.drawRoundRect(
            color = equipDark,
            topLeft = Offset(left, soleY),
            size = Size(px(20f), px(5.5f)),
            cornerRadius = CornerRadius(px(2.5f)),
        )
        scope.drawRoundRect(
            color = color.copy(alpha = 0.9f),
            topLeft = Offset(left + px(1f), soleY - px(3f)),
            size = Size(px(16f), px(4f)),
            cornerRadius = CornerRadius(px(2f)),
        )
    }

    /** Capsule limb with subtle glow when highlighted as primary muscle! */
    fun limb(a: Offset, b: Offset, widthDp: Float, color: Color = skinNear, glow: Float = 0f) {
        val sw = px(widthDp)
        if (glow > 0.02f) {
            scope.drawLine(accent.copy(alpha = 0.30f * glow), a, b, strokeWidth = sw * 1.55f, cap = StrokeCap.Round)
        }
        // Subtle darker rim outline gives sculpted figure depth
        scope.drawLine(Color(0xFF0A0D14).copy(alpha = 0.35f), a, b, strokeWidth = sw + px(2f), cap = StrokeCap.Round)
        scope.drawLine(color, a, b, strokeWidth = sw, cap = StrokeCap.Round)
        if (glow > 0.02f) {
            scope.drawLine(accent.copy(alpha = 0.88f * glow), a, b, strokeWidth = sw * 0.48f, cap = StrokeCap.Round)
        }
        // Subtle specular joint pin
        scope.drawCircle(color.copy(alpha = 0.92f), sw * 0.28f, a)
        scope.drawCircle(color.copy(alpha = 0.92f), sw * 0.28f, b)
    }

    fun head(center: Offset, radiusDp: Float = 10.5f, color: Color = skinNear, facingDir: Float = 0f) {
        val r = px(radiusDp)
        scope.drawCircle(Color(0xFF0A0D14).copy(alpha = 0.35f), r + px(1.2f), center)
        scope.drawCircle(color, r, center)
        if (facingDir != 0f) {
            // Subtle athletic cap/profile visor cue so facing direction reads instantaneously
            scope.drawCircle(accent.copy(alpha = 0.85f), px(2.2f), Offset(center.x + facingDir * r * 0.55f, center.y - r * 0.15f))
        }
    }

    fun motionGuide(a: Offset, b: Offset) {
        scope.drawLine(
            accent.copy(alpha = 0.45f),
            a, b,
            strokeWidth = px(1.8f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(px(5f), px(5f))),
            cap = StrokeCap.Round,
        )
        scope.drawCircle(accent.copy(alpha = 0.6f), px(3f), a)
        scope.drawCircle(accent.copy(alpha = 0.9f), px(3.5f), b)
    }

    fun barbellEnd(center: Offset, plateRadiusDp: Float = 20f) {
        scope.drawCircle(equipDark, px(plateRadiusDp), center)
        scope.drawCircle(platePrimary, px(plateRadiusDp), center, style = Stroke(px(3.5f)))
        scope.drawCircle(equip, px(5.5f), center)
    }

    fun barbellFront(center: Offset, halfSpanFrac: Float = 0.24f, plateHDp: Float = 22f, ez: Boolean = false) {
        val left = Offset(center.x - w * halfSpanFrac, center.y)
        val right = Offset(center.x + w * halfSpanFrac, center.y)
        if (ez) {
            val mid = Path().apply {
                moveTo(left.x, left.y)
                lineTo(center.x - w * 0.11f, center.y)
                lineTo(center.x - w * 0.06f, center.y + px(5f))
                lineTo(center.x, center.y - px(2f))
                lineTo(center.x + w * 0.06f, center.y + px(5f))
                lineTo(center.x + w * 0.11f, center.y)
                lineTo(right.x, right.y)
            }
            scope.drawPath(mid, equip, style = Stroke(px(4.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            scope.drawLine(equip, left, right, strokeWidth = px(4.5f), cap = StrokeCap.Round)
        }
        val pw = px(7f)
        val ph = px(plateHDp)
        scope.drawRoundRect(platePrimary, Offset(left.x - pw * 0.5f, center.y - ph), Size(pw, ph * 2f), CornerRadius(px(3f)))
        scope.drawRoundRect(plateSecondary, Offset(left.x - pw * 1.9f, center.y - ph * 0.78f), Size(pw * 1.05f, ph * 1.56f), CornerRadius(px(3f)))
        scope.drawRoundRect(platePrimary, Offset(right.x - pw * 0.5f, center.y - ph), Size(pw, ph * 2f), CornerRadius(px(3f)))
        scope.drawRoundRect(plateSecondary, Offset(right.x + pw * 0.85f, center.y - ph * 0.78f), Size(pw * 1.05f, ph * 1.56f), CornerRadius(px(3f)))
    }

    fun dumbbellSide(center: Offset, angleDeg: Float = 0f, scale: Float = 1f) {
        scope.rotate(angleDeg, center) {
            scope.drawRoundRect(
                equipDark,
                Offset(center.x - px(10f * scale), center.y - px(10f * scale)),
                Size(px(20f * scale), px(20f * scale)),
                CornerRadius(px(4f * scale)),
            )
            scope.drawRoundRect(
                platePrimary,
                Offset(center.x - px(10f * scale), center.y - px(10f * scale)),
                Size(px(20f * scale), px(20f * scale)),
                CornerRadius(px(4f * scale)),
                style = Stroke(px(2.5f)),
            )
            scope.drawCircle(equip, px(3.5f * scale), center)
        }
    }

    fun dumbbellFront(center: Offset, scale: Float = 1f) {
        val hw = px(13f * scale)
        val hh = px(8f * scale)
        scope.drawLine(equip, Offset(center.x - hw, center.y), Offset(center.x + hw, center.y), strokeWidth = px(4f * scale))
        scope.drawRoundRect(platePrimary, Offset(center.x - hw - px(4f * scale), center.y - hh), Size(px(7f * scale), hh * 2f), CornerRadius(px(2.5f)))
        scope.drawRoundRect(platePrimary, Offset(center.x + hw - px(3f * scale), center.y - hh), Size(px(7f * scale), hh * 2f), CornerRadius(px(2.5f)))
    }

    fun cableTower(xFrac: Float, pulleyYFrac: Float, handle: Offset, stackLoad: Float = t) {
        val tx = boxLeft + w * xFrac
        val py = boxTop + h * pulleyYFrac
        // Vertical post + base
        scope.drawLine(equipDark, Offset(tx, boxTop + h * 0.10f), Offset(tx, floorY), strokeWidth = px(7f), cap = StrokeCap.Round)
        scope.drawLine(equipDark, Offset(tx - px(16f), floorY), Offset(tx + px(16f), floorY), strokeWidth = px(6f), cap = StrokeCap.Round)
        // Moving weight stack
        val stackY = boxTop + lerp(h * 0.62f, h * 0.44f, stackLoad)
        scope.drawRoundRect(plateSecondary.copy(alpha = 0.65f), Offset(tx - px(11f), stackY), Size(px(22f), px(34f)), CornerRadius(px(3f)))
        // Pulley wheel
        scope.drawCircle(equip, px(6f), Offset(tx, py))
        // Taut steel cable line
        scope.drawLine(equip.copy(alpha = 0.9f), Offset(tx, py), handle, strokeWidth = px(2.2f))
    }

    fun flatBench(leftFrac: Float, rightFrac: Float, topFrac: Float) {
        val l = boxLeft + w * leftFrac
        val r = boxLeft + w * rightFrac
        val top = boxTop + h * topFrac
        scope.drawLine(equipDark, Offset(l + px(14f), top), Offset(l + px(14f), floorY), strokeWidth = px(5f))
        scope.drawLine(equipDark, Offset(r - px(14f), top), Offset(r - px(14f), floorY), strokeWidth = px(5f))
        scope.drawRoundRect(bench, Offset(l, top - px(5f)), Size(r - l, px(11f)), CornerRadius(px(5f)))
    }

    fun pullupBar(yFrac: Float = 0.15f) {
        val y = boxTop + h * yFrac
        scope.drawLine(equipDark, Offset(boxLeft + w * 0.24f, y), Offset(boxLeft + w * 0.24f, floorY), strokeWidth = px(4.5f))
        scope.drawLine(equipDark, Offset(boxLeft + w * 0.76f, y), Offset(boxLeft + w * 0.76f, floorY), strokeWidth = px(4.5f))
        scope.drawLine(equip, Offset(boxLeft + w * 0.22f, y), Offset(boxLeft + w * 0.78f, y), strokeWidth = px(6f), cap = StrokeCap.Round)
    }
}

private fun drawExerciseScene(ctx: StudioContext, type: AnimType, cardioInclinePct: Float, cardioIsJog: Boolean) = with(ctx) {
    val glow = 0.35f + 0.65f * t
    when (type) {
        AnimType.DEADLIFT -> {
            // Grounded feet strictly on floorY with realistic hinge & vertical bar path!
            val ankleY = floorY - px(6f)
            val ankle = Offset(boxLeft + w * 0.50f, ankleY)
            val knee = pt(lerp(0.555f, 0.505f), lerp(0.65f, 0.61f))
            val hip = pt(lerp(0.37f, 0.495f), lerp(0.52f, 0.46f))
            val shoulder = pt(lerp(0.545f, 0.50f), lerp(0.31f, 0.24f))
            val hd = Offset(shoulder.x + lerp(px(12f), 0f), shoulder.y - px(14f))
            val bar = Offset(boxLeft + w * lerp(0.57f, 0.545f), lerp(floorY - px(21f), boxTop + h * 0.49f))
            motionGuide(Offset(boxLeft + w * 0.57f, floorY - px(21f)), Offset(boxLeft + w * 0.545f, boxTop + h * 0.49f))
            // Far leg + shorts depth
            limb(hip, knee, 11.5f, skinFar, glow * 0.35f)
            limb(knee, ankle, 9.5f, skinFar)
            // Torso athletic singlet + glowing lower/upper back
            limb(hip, shoulder, 15.5f, Color(0xFF475569), glow)
            // Near leg + glowing hamstrings & glutes
            limb(hip, knee, 12.5f, skinNear, glow * 0.85f)
            limb(knee, ankle, 10f, skinNear)
            footOnFloor(ankle, dir = 1f)
            // Arms hanging straight onto bar
            limb(shoulder, bar, 8.5f, skinNear, glow * 0.18f)
            head(hd, 9.5f, facingDir = 1f)
            barbellEnd(bar, 20f)
        }

        AnimType.ROMANIAN_DEADLIFT -> {
            val ankle = Offset(boxLeft + w * 0.50f, floorY - px(6f))
            val knee = pt(lerp(0.525f, 0.50f), 0.62f)
            val hip = pt(lerp(0.34f, 0.495f), lerp(0.47f, 0.46f))
            val shoulder = pt(lerp(0.58f, 0.50f), lerp(0.42f, 0.24f))
            val hd = Offset(shoulder.x + lerp(px(13f), 0f), shoulder.y - px(13f))
            val bar = pt(lerp(0.58f, 0.54f), lerp(0.65f, 0.49f))
            motionGuide(pt(0.58f, 0.65f), pt(0.54f, 0.49f))
            limb(hip, knee, 12.5f, skinNear, glow)
            limb(knee, ankle, 10f, skinNear)
            footOnFloor(ankle, dir = 1f)
            limb(hip, shoulder, 15f, Color(0xFF475569), glow * 0.55f)
            limb(shoulder, bar, 8.5f, skinNear)
            head(hd, 9.5f, facingDir = 1f)
            barbellEnd(bar, 17f)
        }

        AnimType.PULL_UP -> {
            pullupBar(0.15f)
            val lift = lerp(0.0f, 0.17f)
            val shL = pt(0.41f, 0.45f - lift)
            val shR = pt(0.59f, 0.45f - lift)
            val hipL = pt(0.44f, 0.67f - lift)
            val hipR = pt(0.56f, 0.67f - lift)
            val handL = pt(0.33f, 0.15f)
            val handR = pt(0.67f, 0.15f)
            val elL = pt(lerp(0.35f, 0.28f), lerp(0.30f, 0.42f) - lift * 0.5f)
            val elR = pt(lerp(0.65f, 0.72f), lerp(0.30f, 0.42f) - lift * 0.5f)
            motionGuide(pt(0.50f, 0.36f), pt(0.50f, 0.19f))
            limb(shL, elL, 9.5f, skinNear, glow * 0.5f)
            limb(elL, handL, 8f, skinNear, glow * 0.4f)
            limb(shR, elR, 9.5f, skinNear, glow * 0.5f)
            limb(elR, handR, 8f, skinNear, glow * 0.4f)
            // Torso lats triangle glow
            val torsoPath = Path().apply {
                moveTo(shL.x, shL.y); lineTo(shR.x, shR.y); lineTo(hipR.x, hipR.y); lineTo(hipL.x, hipL.y); close()
            }
            scope.drawPath(torsoPath, skinNear)
            scope.drawPath(torsoPath, accent.copy(alpha = 0.55f * glow))
            limb(hipL, pt(0.46f, 0.84f - lift * 0.7f), 11f, skinNear)
            limb(hipR, pt(0.54f, 0.84f - lift * 0.7f), 11f, skinNear)
            head(pt(0.50f, 0.35f - lift), 10.5f)
        }

        AnimType.LAT_PULLDOWN -> {
            // Tower + overhead cable + seat
            val tx = boxLeft + w * 0.50f
            scope.drawLine(equipDark, Offset(tx, boxTop + h * 0.08f), Offset(tx, boxTop + h * 0.14f), strokeWidth = px(6f))
            scope.drawLine(equipDark, pt(0.40f, 0.74f), pt(0.60f, 0.74f), strokeWidth = px(8f), cap = StrokeCap.Round)
            scope.drawLine(equipDark, Offset(tx, boxTop + h * 0.74f), Offset(tx, floorY), strokeWidth = px(6f))
            val barY = lerp(0.21f, 0.44f)
            scope.drawLine(equip, Offset(tx, boxTop + h * 0.10f), Offset(tx, boxTop + h * barY), strokeWidth = px(2.5f))
            scope.drawLine(platePrimary, pt(0.29f, barY), pt(0.71f, barY), strokeWidth = px(5.5f), cap = StrokeCap.Round)
            motionGuide(pt(0.75f, 0.21f), pt(0.75f, 0.44f))
            val shL = pt(0.41f, 0.47f); val shR = pt(0.59f, 0.47f)
            val elL = pt(lerp(0.35f, 0.30f), lerp(0.34f, 0.56f))
            val elR = pt(lerp(0.65f, 0.70f), lerp(0.34f, 0.56f))
            val hipR = pt(0.55f, 0.71f); val hipL = pt(0.45f, 0.71f)
            val torso = Path().apply {
                moveTo(shL.x, shL.y); lineTo(shR.x, shR.y); lineTo(hipR.x, hipR.y); lineTo(hipL.x, hipL.y); close()
            }
            scope.drawPath(torso, skinNear)
            scope.drawPath(torso, accent.copy(alpha = 0.6f * glow))
            limb(shL, elL, 9.5f, skinNear, glow * 0.4f); limb(elL, pt(0.32f, barY), 8f, skinNear)
            limb(shR, elR, 9.5f, skinNear, glow * 0.4f); limb(elR, pt(0.68f, barY), 8f, skinNear)
            limb(pt(0.45f, 0.71f), pt(0.42f, 0.85f), 10f, skinFar)
            limb(pt(0.55f, 0.71f), pt(0.58f, 0.85f), 10f, skinFar)
            head(pt(0.50f, 0.38f), 10.5f)
        }

        AnimType.SINGLE_ARM_DB_ROW -> {
            flatBench(0.30f, 0.72f, 0.66f)
            val hip = pt(0.36f, 0.49f)
            val sh = pt(0.58f, 0.43f)
            val handBrace = pt(0.62f, 0.65f)
            val handRow = pt(lerp(0.58f, 0.44f), lerp(0.75f, 0.52f))
            val elbow = pt(lerp(0.58f, 0.43f), lerp(0.59f, 0.38f))
            motionGuide(pt(0.58f, 0.75f), pt(0.44f, 0.52f))
            limb(sh, handBrace, 8.5f, skinFar) // brace arm
            limb(hip, pt(0.38f, 0.65f), 11f, skinFar); limb(pt(0.38f, 0.65f), pt(0.24f, 0.66f), 9f, skinFar)
            limb(hip, pt(0.25f, 0.84f), 11.5f, skinNear)
            limb(hip, sh, 15.5f, skinNear, glow)
            limb(sh, elbow, 10f, skinNear, glow * 0.55f)
            limb(elbow, handRow, 8.5f, skinNear)
            head(pt(0.67f, 0.40f), 10f)
            dumbbellSide(handRow, scale = 0.9f)
        }

        AnimType.SEATED_CABLE_ROW -> {
            val handle = pt(lerp(0.34f, 0.56f), 0.51f)
            cableTower(0.14f, 0.51f, handle)
            flatBench(0.44f, 0.78f, 0.67f)
            val hip = pt(0.62f, 0.63f)
            val sh = pt(lerp(0.55f, 0.64f), 0.40f)
            val elbow = pt(lerp(0.44f, 0.74f), lerp(0.47f, 0.52f))
            motionGuide(pt(0.34f, 0.51f), pt(0.56f, 0.51f))
            // Footplate angled wall
            scope.drawLine(equipDark, pt(0.24f, 0.56f), pt(0.29f, 0.72f), strokeWidth = px(6f), cap = StrokeCap.Round)
            limb(hip, pt(0.42f, 0.61f), 11.5f, skinNear); limb(pt(0.42f, 0.61f), pt(0.27f, 0.63f), 9.5f, skinNear)
            limb(hip, sh, 15f, Color(0xFF475569), glow)
            limb(sh, elbow, 9.5f, skinNear, glow * 0.5f)
            limb(elbow, handle, 8.5f, skinNear)
            // FIXED HEAD: directly anchored relative to sh (never sh.x / w!)
            head(Offset(sh.x - px(1.5f), sh.y - px(16f)), 9.5f, facingDir = -1f)
            scope.drawCircle(platePrimary, px(5.5f), handle)
        }

        AnimType.CHEST_SUPPORTED_ROW -> {
            // Angled chest pad
            scope.drawLine(bench, pt(0.45f, 0.40f), pt(0.58f, 0.68f), strokeWidth = px(13f), cap = StrokeCap.Round)
            scope.drawLine(equipDark, pt(0.52f, 0.56f), pt(0.52f, 0.86f), strokeWidth = px(6f))
            val hip = pt(0.62f, 0.66f)
            val sh = pt(0.49f, 0.42f)
            val hand = pt(lerp(0.29f, 0.54f), lerp(0.56f, 0.49f))
            val el = pt(lerp(0.38f, 0.63f), lerp(0.51f, 0.42f))
            motionGuide(pt(0.29f, 0.56f), pt(0.54f, 0.49f))
            limb(hip, pt(0.74f, 0.84f), 11f, skinNear)
            limb(hip, sh, 15.5f, skinNear, glow)
            limb(sh, el, 10f, skinNear, glow * 0.55f)
            limb(el, hand, 8.5f, skinNear)
            head(pt(0.43f, 0.33f), 10f)
            dumbbellSide(hand, scale = 0.85f)
        }

        AnimType.FACE_PULL -> {
            val handle = pt(lerp(0.34f, 0.58f), lerp(0.32f, 0.25f))
            cableTower(0.16f, 0.28f, handle)
            val hip = pt(0.64f, 0.53f)
            val sh = pt(0.62f, 0.31f)
            val el = pt(lerp(0.48f, 0.72f), lerp(0.34f, 0.29f))
            motionGuide(pt(0.34f, 0.32f), pt(0.58f, 0.25f))
            limb(hip, pt(0.56f, 0.84f), 11f, skinFar)
            limb(hip, pt(0.70f, 0.84f), 11f, skinNear)
            limb(hip, sh, 15f, skinNear, glow * 0.3f)
            limb(sh, el, 10f, skinNear, glow)
            limb(el, handle, 8.5f, skinNear, glow * 0.6f)
            head(pt(0.61f, 0.21f), 10f)
            scope.drawLine(platePrimary, handle, Offset(handle.x, handle.y + px(14f)), strokeWidth = px(4f), cap = StrokeCap.Round)
        }

        AnimType.BICEP_CURL, AnimType.HAMMER_CURL, AnimType.REVERSE_EZ_CURL -> {
            val isReverse = type == AnimType.REVERSE_EZ_CURL
            val isHammer = type == AnimType.HAMMER_CURL
            val hip = pt(0.47f, 0.54f)
            val sh = pt(0.47f, 0.30f)
            val el = pt(0.50f, 0.49f)
            val angleRad = lerp(PI.toFloat() * 0.46f, -PI.toFloat() * 0.38f)
            val forearmLen = h * 0.19f
            val hand = Offset(el.x + cos(angleRad) * forearmLen, el.y + sin(angleRad) * forearmLen)
            motionGuide(
                Offset(el.x + cos(PI.toFloat() * 0.46f) * forearmLen, el.y + sin(PI.toFloat() * 0.46f) * forearmLen),
                Offset(el.x + cos(-PI.toFloat() * 0.38f) * forearmLen, el.y + sin(-PI.toFloat() * 0.38f) * forearmLen),
            )
            limb(hip, pt(0.45f, 0.84f), 11f, skinFar)
            limb(hip, pt(0.49f, 0.84f), 11.5f, skinNear)
            limb(hip, sh, 15.5f, skinNear)
            // Upper arm (bicep glows on bicep curl; brachialis on hammer)
            limb(sh, el, 11f, skinNear, glow = if (isReverse) glow * 0.3f else glow)
            // Forearm (glows vividly on hammer & reverse EZ!)
            limb(el, hand, 9f, skinNear, glow = if (isReverse) glow else if (isHammer) glow * 0.9f else glow * 0.3f)
            head(pt(0.47f, 0.20f), 10.5f)
            if (isReverse) {
                barbellEnd(hand, 12f)
            } else {
                dumbbellSide(hand, angleDeg = if (isHammer) 90f else 0f, scale = 0.8f)
            }
        }

        AnimType.FLAT_BENCH_PRESS -> {
            flatBench(0.24f, 0.78f, 0.58f)
            val hip = pt(0.62f, 0.55f)
            val sh = pt(0.36f, 0.52f)
            val hand = pt(0.39f, lerp(0.42f, 0.22f))
            val el = pt(lerp(0.45f, 0.40f), lerp(0.61f, 0.36f))
            motionGuide(pt(0.39f, 0.42f), pt(0.39f, 0.22f))
            limb(hip, pt(0.76f, 0.62f), 12f, skinNear)
            limb(pt(0.76f, 0.62f), pt(0.79f, 0.84f), 10f, skinNear)
            limb(sh, hip, 15f, skinNear, glow * 0.8f) // chest arch
            limb(sh, el, 10f, skinNear, glow * 0.6f)
            limb(el, hand, 8.5f, skinNear, glow * 0.85f)
            head(pt(0.27f, 0.51f), 9.5f)
            barbellEnd(hand, 19f)
        }

        AnimType.INCLINE_DB_PRESS -> {
            // 30 deg incline bench
            scope.drawLine(bench, pt(0.30f, 0.36f), pt(0.58f, 0.64f), strokeWidth = px(13f), cap = StrokeCap.Round)
            scope.drawLine(bench, pt(0.58f, 0.64f), pt(0.76f, 0.64f), strokeWidth = px(11f), cap = StrokeCap.Round)
            scope.drawLine(equipDark, pt(0.42f, 0.49f), pt(0.42f, floorY), strokeWidth = px(5f))
            scope.drawLine(equipDark, pt(0.68f, 0.64f), pt(0.68f, floorY), strokeWidth = px(5f))
            val hip = pt(0.57f, 0.61f)
            val sh = pt(0.38f, 0.40f)
            val hand = pt(lerp(0.42f, 0.45f), lerp(0.36f, 0.16f))
            val el = pt(lerp(0.49f, 0.42f), lerp(0.50f, 0.28f))
            motionGuide(pt(0.45f, 0.36f), pt(0.45f, 0.16f))
            limb(hip, pt(0.74f, 0.66f), 11.5f, skinNear); limb(pt(0.74f, 0.66f), pt(0.77f, 0.84f), 9.5f, skinNear)
            limb(sh, hip, 15f, skinNear, glow * 0.9f)
            limb(sh, el, 10f, skinNear, glow * 0.55f)
            limb(el, hand, 8.5f, skinNear, glow * 0.7f)
            head(pt(0.32f, 0.31f), 9.5f)
            dumbbellSide(hand, scale = 0.8f)
        }

        AnimType.OVERHEAD_PRESS -> {
            val hip = pt(0.50f, 0.58f)
            val shL = pt(0.42f, 0.36f); val shR = pt(0.58f, 0.36f)
            val handY = lerp(0.34f, 0.13f)
            val elY = lerp(0.44f, 0.24f)
            motionGuide(pt(0.79f, 0.34f), pt(0.79f, 0.13f))
            limb(pt(0.45f, 0.58f), pt(0.44f, 0.84f), 11f, skinNear)
            limb(pt(0.55f, 0.58f), pt(0.56f, 0.84f), 11f, skinNear)
            limb(pt(0.50f, 0.58f), pt(0.50f, 0.36f), 18f, skinNear)
            limb(shL, pt(0.36f, elY), 10f, skinNear, glow)
            limb(pt(0.36f, elY), pt(0.34f, handY), 8.5f, skinNear, glow * 0.8f)
            limb(shR, pt(0.64f, elY), 10f, skinNear, glow)
            limb(pt(0.64f, elY), pt(0.66f, handY), 8.5f, skinNear, glow * 0.8f)
            head(pt(0.50f, 0.25f), 10f)
            barbellFront(pt(0.50f, handY), halfSpanFrac = 0.24f, plateHDp = 18f)
        }

        AnimType.LATERAL_RAISE -> {
            val shL = pt(0.41f, 0.35f); val shR = pt(0.59f, 0.35f)
            val ang = lerp(PI.toFloat() * 0.48f, 0.04f)
            val armLen = h * 0.29f
            val hL = Offset(shL.x - cos(ang) * armLen, shL.y + sin(ang) * armLen)
            val hR = Offset(shR.x + cos(ang) * armLen, shR.y + sin(ang) * armLen)
            motionGuide(Offset(shR.x + 8f, shR.y + armLen), Offset(shR.x + armLen, shR.y + 4f))
            limb(pt(0.45f, 0.57f), pt(0.44f, 0.84f), 11f, skinNear)
            limb(pt(0.55f, 0.57f), pt(0.56f, 0.84f), 11f, skinNear)
            limb(pt(0.50f, 0.57f), pt(0.50f, 0.35f), 18f, skinNear)
            limb(shL, hL, 9f, skinNear, glow)
            limb(shR, hR, 9f, skinNear, glow)
            scope.drawCircle(accent.copy(alpha = 0.8f * glow), px(9f), shL)
            scope.drawCircle(accent.copy(alpha = 0.8f * glow), px(9f), shR)
            head(pt(0.50f, 0.25f), 10f)
            dumbbellFront(hL, 0.72f)
            dumbbellFront(hR, 0.72f)
        }

        AnimType.OVERHEAD_TRICEP_EXT -> {
            val hip = pt(0.54f, 0.56f)
            val sh = pt(0.56f, 0.34f)
            val el = pt(0.55f, 0.19f)
            val hand = pt(lerp(0.41f, 0.57f), lerp(0.24f, 0.08f))
            cableTower(0.18f, 0.60f, hand)
            motionGuide(pt(0.41f, 0.24f), pt(0.57f, 0.08f))
            limb(hip, pt(0.47f, 0.84f), 11f, skinFar)
            limb(hip, pt(0.60f, 0.84f), 11f, skinNear)
            limb(hip, sh, 15f, skinNear)
            limb(sh, el, 10.5f, skinNear, glow)
            limb(el, hand, 8.5f, skinNear, glow * 0.75f)
            head(pt(0.57f, 0.25f), 9.5f)
        }

        AnimType.TRICEP_PUSHDOWN -> {
            val hand = pt(lerp(0.36f, 0.39f), lerp(0.39f, 0.63f))
            cableTower(0.20f, 0.12f, hand)
            val hip = pt(0.58f, 0.54f)
            val sh = pt(0.54f, 0.32f)
            val el = pt(0.51f, 0.46f)
            motionGuide(pt(0.36f, 0.39f), pt(0.39f, 0.63f))
            limb(hip, pt(0.54f, 0.84f), 11f, skinFar)
            limb(hip, pt(0.61f, 0.84f), 11f, skinNear)
            limb(hip, sh, 15f, skinNear)
            limb(sh, el, 10.5f, skinNear, glow)
            limb(el, hand, 9f, skinNear, glow * 0.65f)
            head(pt(0.53f, 0.22f), 10f)
            scope.drawCircle(platePrimary, px(5.5f), hand)
        }

        AnimType.LEG_PRESS -> {
            // 45° rails + angled seat
            scope.drawLine(equipDark, pt(0.26f, 0.78f), pt(0.84f, 0.18f), strokeWidth = px(6f))
            scope.drawLine(bench, pt(0.20f, 0.50f), pt(0.34f, 0.72f), strokeWidth = px(13f), cap = StrokeCap.Round)
            scope.drawLine(bench, pt(0.34f, 0.72f), pt(0.46f, 0.72f), strokeWidth = px(11f), cap = StrokeCap.Round)
            val sled = pt(lerp(0.56f, 0.74f), lerp(0.48f, 0.30f))
            scope.rotate(-45f, sled) {
                scope.drawRoundRect(platePrimary, Offset(sled.x - px(5f), sled.y - px(28f)), Size(px(12f), px(56f)), CornerRadius(px(4f)))
                scope.drawRoundRect(equipDark, Offset(sled.x + px(9f), sled.y - px(22f)), Size(px(14f), px(44f)), CornerRadius(px(4f)))
            }
            val hip = pt(0.36f, 0.68f)
            val knee = pt(lerp(0.42f, 0.57f), lerp(0.47f, 0.50f))
            val foot = Offset(sled.x - px(4f), sled.y + px(2f))
            motionGuide(pt(0.56f, 0.48f), pt(0.74f, 0.30f))
            limb(pt(0.26f, 0.52f), hip, 14f, skinNear)
            limb(hip, knee, 14f, skinNear, glow)
            limb(knee, foot, 11f, skinNear, glow * 0.4f)
            head(pt(0.21f, 0.45f), 9.5f)
        }

        AnimType.GOBLET_SQUAT, AnimType.BODYWEIGHT_SQUAT -> {
            val drop = lerp(0.19f, 0.0f) // t=1 => standing tall squeeze, t=0 => deep squat
            val ankle = Offset(boxLeft + w * 0.50f, floorY - px(6f))
            val knee = pt(lerp(0.60f, 0.51f), lerp(0.65f, 0.62f))
            val hip = pt(lerp(0.38f, 0.495f), 0.47f + drop)
            val sh = pt(lerp(0.49f, 0.50f), 0.26f + drop * 0.85f)
            val hd = Offset(sh.x, sh.y - px(14f))
            val hand = Offset(sh.x + px(14f), sh.y + px(10f))
            motionGuide(pt(0.38f, 0.66f), pt(0.495f, 0.47f))
            limb(hip, knee, 13f, skinNear, glow)
            limb(knee, ankle, 10f, skinNear, glow * 0.25f)
            footOnFloor(ankle, dir = 1f)
            limb(hip, sh, 15f, Color(0xFF475569))
            limb(sh, hand, 8.5f, skinNear)
            head(hd, 9.5f, facingDir = 1f)
            if (type == AnimType.GOBLET_SQUAT) {
                dumbbellSide(hand, angleDeg = 90f, scale = 0.85f)
            }
        }

        AnimType.WALKING_LUNGES -> {
            val drop = lerp(0.14f, 0.0f)
            val hip = pt(0.50f, 0.47f + drop)
            val sh = pt(0.51f, 0.26f + drop)
            val kneeF = pt(0.64f, 0.63f + drop * 0.4f)
            val footF = pt(0.67f, 0.84f)
            val kneeB = pt(0.37f, 0.68f + drop * 0.85f)
            val footB = pt(0.27f, 0.84f)
            limb(hip, kneeB, 12f, skinFar, glow * 0.5f); limb(kneeB, footB, 9.5f, skinFar)
            limb(hip, kneeF, 13.5f, skinNear, glow); limb(kneeF, footF, 10.5f, skinNear)
            limb(hip, sh, 15f, skinNear)
            head(pt(0.52f, 0.17f + drop), 10f)
        }

        AnimType.LEG_CURL -> {
            flatBench(0.22f, 0.72f, 0.58f)
            val hip = pt(0.48f, 0.54f)
            val knee = pt(0.66f, 0.56f)
            val ang = lerp(0.12f, -PI.toFloat() * 0.55f)
            val shinLen = h * 0.22f
            val ankle = Offset(knee.x + cos(ang) * shinLen, knee.y + sin(ang) * shinLen)
            motionGuide(Offset(knee.x + shinLen, knee.y + 8f), Offset(knee.x, knee.y - shinLen))
            limb(pt(0.27f, 0.53f), hip, 14f, skinNear)
            limb(hip, knee, 13f, skinNear, glow)
            limb(knee, ankle, 10f, skinNear, glow * 0.5f)
            scope.drawCircle(platePrimary, px(8f), ankle) // roller pad
            head(pt(0.21f, 0.51f), 9.5f)
        }

        AnimType.CALF_RAISE -> {
            // Raised calf block
            scope.drawRoundRect(equipDark, pt(0.40f, 0.80f), Size(w * 0.20f, h * 0.06f), CornerRadius(px(3f)))
            val lift = lerp(-0.03f, 0.065f)
            val ankle = pt(0.50f, 0.78f - lift)
            val knee = pt(0.50f, 0.60f - lift)
            val hip = pt(0.50f, 0.43f - lift)
            val sh = pt(0.50f, 0.24f - lift)
            motionGuide(pt(0.68f, 0.81f), pt(0.68f, 0.70f))
            limb(hip, knee, 13f, skinNear)
            limb(knee, ankle, 11f, skinNear, glow)
            limb(ankle, pt(0.57f, 0.81f), 8f, skinNear)
            limb(hip, sh, 15f, skinNear)
            head(pt(0.50f, 0.15f - lift), 9.5f)
        }

        AnimType.PLANK -> {
            val wobble = sin(rawPhase * 2f * PI).toFloat() * 0.008f
            val sh = pt(0.32f, 0.58f + wobble)
            val hip = pt(0.55f, 0.60f + wobble)
            val foot = pt(0.80f, 0.82f)
            val el = pt(0.31f, 0.81f)
            // Straight-line alignment reference!
            scope.drawLine(accent.copy(alpha = 0.4f), pt(0.23f, 0.56f), foot, strokeWidth = px(1.5f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(px(5f), px(5f))))
            limb(sh, el, 9.5f, skinNear, glow * 0.35f)
            limb(el, pt(0.22f, 0.82f), 8f, skinNear)
            limb(sh, hip, 14.5f, skinNear, glow)
            limb(hip, foot, 12f, skinNear, glow * 0.4f)
            head(pt(0.24f, 0.52f + wobble), 9.5f)
        }

        AnimType.WRIST_CURL -> {
            // Zoomed side-view forearm on bench + flexing wrist cupping DB!
            flatBench(0.14f, 0.56f, 0.62f)
            val el = pt(0.22f, 0.56f)
            val wrist = pt(0.57f, 0.56f)
            val ang = lerp(0.55f, -0.78f)
            val handLen = w * 0.14f
            val hand = Offset(wrist.x + cos(ang) * handLen, wrist.y + sin(ang) * handLen)
            motionGuide(
                Offset(wrist.x + cos(0.55f) * handLen, wrist.y + sin(0.55f) * handLen),
                Offset(wrist.x + cos(-0.78f) * handLen, wrist.y + sin(-0.78f) * handLen),
            )
            limb(el, wrist, 24f, skinNear, glow) // zoomed thick forearm flexors!
            limb(wrist, hand, 13f, skinNear, glow * 0.85f)
            dumbbellSide(hand, scale = 1.15f)
        }

        AnimType.STRAP_PRONATION -> {
            // Zoomed arm-wrestler strap pronation rotation!
            val el = pt(0.32f, 0.66f)
            val hand = pt(0.60f, 0.46f)
            cableTower(0.84f, 0.46f, hand)
            // Circular rotation arrow around forearm
            scope.drawArc(
                accent.copy(alpha = 0.75f),
                startAngle = -140f,
                sweepAngle = 210f * t + 30f,
                useCenter = false,
                topLeft = pt(0.39f, 0.38f),
                size = Size(px(58f), px(58f)),
                style = Stroke(px(3.5f), cap = StrokeCap.Round),
            )
            limb(pt(0.26f, 0.36f), el, 20f, skinNear, glow * 0.35f)
            limb(el, hand, 22f, skinNear, glow)
            // Strap wrapping thumb knuckle!
            scope.drawLine(accent, Offset(hand.x - px(4f), hand.y - px(10f)), Offset(hand.x + px(4f), hand.y + px(12f)), strokeWidth = px(5f), cap = StrokeCap.Round)
        }

        AnimType.HANGING_KNEE_RAISE -> {
            pullupBar(0.14f)
            val sh = pt(0.50f, 0.38f)
            val hip = pt(lerp(0.50f, 0.46f), lerp(0.58f, 0.56f))
            val knee = pt(lerp(0.51f, 0.68f), lerp(0.74f, 0.50f))
            val foot = pt(lerp(0.49f, 0.63f), lerp(0.85f, 0.63f))
            motionGuide(pt(0.51f, 0.74f), pt(0.68f, 0.50f))
            limb(sh, pt(0.50f, 0.14f), 9f, skinNear, glow * 0.3f)
            limb(sh, hip, 14f, skinNear, glow)
            limb(hip, knee, 12f, skinNear, glow * 0.6f)
            limb(knee, foot, 9.5f, skinNear)
            head(pt(0.50f, 0.29f), 9.5f)
        }

        // === WARMUPS & STRETCHES ===
        AnimType.ARM_CIRCLES -> {
            val sh = pt(0.50f, 0.36f)
            val ang = rawPhase * 2f * PI.toFloat()
            val r = h * 0.18f
            val hand = Offset(sh.x + cos(ang) * r, sh.y + sin(ang) * r)
            scope.drawCircle(accent.copy(alpha = 0.3f), r, sh, style = Stroke(px(2f)))
            limb(pt(0.50f, 0.60f), pt(0.47f, 0.84f), 11f, skinFar)
            limb(pt(0.50f, 0.60f), pt(0.53f, 0.84f), 11f, skinNear)
            limb(pt(0.50f, 0.60f), sh, 15f, skinNear)
            limb(sh, hand, 9f, skinNear, glow)
            head(pt(0.50f, 0.25f), 10f)
        }

        AnimType.BAND_PULL_APART -> {
            val shL = pt(0.42f, 0.36f); val shR = pt(0.58f, 0.36f)
            val spread = lerp(0.08f, 0.22f)
            val hL = pt(0.42f - spread, 0.38f); val hR = pt(0.58f + spread, 0.38f)
            limb(pt(0.45f, 0.60f), pt(0.44f, 0.84f), 11f, skinNear)
            limb(pt(0.55f, 0.60f), pt(0.56f, 0.84f), 11f, skinNear)
            limb(pt(0.50f, 0.60f), pt(0.50f, 0.36f), 18f, skinNear, glow * 0.4f)
            limb(shL, hL, 9f, skinNear, glow * 0.6f); limb(shR, hR, 9f, skinNear, glow * 0.6f)
            // Draw band IN FRONT of torso so stretch tension is unmistakably clear!
            scope.drawLine(accent, hL, hR, strokeWidth = px(4.5f), cap = StrokeCap.Round)
            head(pt(0.50f, 0.25f), 10f)
        }

        AnimType.CAT_COW -> {
            val midY = lerp(0.44f, 0.60f)
            val pStart = pt(0.34f, 0.54f)
            val pMid = pt(0.50f, midY)
            val pEnd = pt(0.66f, 0.54f)
            val spine = Path().apply {
                moveTo(pStart.x, pStart.y)
                quadraticTo(pMid.x, pMid.y, pEnd.x, pEnd.y)
            }
            scope.drawPath(spine, skinNear, style = Stroke(px(14f), cap = StrokeCap.Round))
            scope.drawPath(spine, accent.copy(alpha = 0.7f * glow), style = Stroke(px(7f), cap = StrokeCap.Round))
            limb(pt(0.34f, 0.54f), pt(0.34f, 0.84f), 9f, skinNear)
            limb(pt(0.66f, 0.54f), pt(0.68f, 0.84f), 11f, skinNear)
            head(pt(0.28f, lerp(0.54f, 0.45f)), 9.5f)
        }

        AnimType.SCAPULAR_PUSHUP -> {
            val shY = lerp(0.54f, 0.60f)
            limb(pt(0.32f, shY), pt(0.32f, 0.82f), 9f, skinNear)
            limb(pt(0.32f, shY), pt(0.56f, 0.59f), 14.5f, skinNear, glow)
            limb(pt(0.56f, 0.59f), pt(0.80f, 0.82f), 11.5f, skinNear)
            head(pt(0.24f, shY - 0.05f), 9.5f)
        }

        AnimType.LEG_SWINGS -> {
            val hip = pt(0.48f, 0.48f)
            val ang = lerp(-0.55f, 0.78f)
            val legLen = h * 0.36f
            val footSwing = Offset(hip.x + sin(ang) * legLen, hip.y + cos(ang) * legLen)
            limb(hip, pt(0.47f, 0.84f), 11f, skinFar)
            limb(hip, footSwing, 11.5f, skinNear, glow)
            limb(hip, pt(0.48f, 0.27f), 14.5f, skinNear)
            head(pt(0.48f, 0.18f), 9.5f)
        }

        AnimType.GLUTE_BRIDGE -> {
            val sh = pt(0.28f, 0.79f)
            val knee = pt(0.66f, 0.58f)
            val foot = pt(0.72f, 0.83f)
            val hip = pt(0.49f, lerp(0.80f, 0.56f))
            motionGuide(pt(0.49f, 0.80f), pt(0.49f, 0.56f))
            limb(sh, hip, 14f, skinNear, glow)
            limb(hip, knee, 12.5f, skinNear, glow * 0.8f)
            limb(knee, foot, 10f, skinNear)
            head(pt(0.20f, 0.78f), 9f)
        }

        AnimType.INCHWORM -> {
            val walk = lerp(0.30f, 0.62f)
            val hip = pt(0.50f, lerp(0.38f, 0.58f))
            val hand = pt(lerp(0.56f, 0.30f), 0.83f)
            val foot = pt(lerp(0.74f, 0.76f), 0.83f)
            limb(hand, hip, 10f, skinNear, glow * walk)
            limb(hip, foot, 11.5f, skinNear, glow * 0.6f)
            head(pt(lerp(0.49f, 0.26f), lerp(0.54f, 0.68f)), 9f)
        }

        AnimType.STRETCH_BACK -> {
            // Vertical rack/post + deep L-shaped lat stretch pulling hips far back!
            val rackX = boxLeft + w * 0.72f
            scope.drawLine(equipDark, Offset(rackX, boxTop + h * 0.14f), Offset(rackX, floorY), strokeWidth = px(7f), cap = StrokeCap.Round)
            val sway = sin(rawPhase * 2f * PI).toFloat() * 0.02f
            val hip = pt(0.34f - sway, 0.46f)
            val ankle = Offset(boxLeft + w * 0.36f, floorY - px(6f))
            val sh = pt(0.54f, 0.36f + sway * 0.5f)
            val hand = Offset(rackX, boxTop + h * 0.35f)
            limb(hip, ankle, 11.5f, skinNear)
            footOnFloor(ankle, dir = 1f)
            limb(hip, sh, 14.5f, Color(0xFF475569), glow) // lat stretch glow
            limb(sh, hand, 8.5f, skinNear, glow * 0.85f)
            head(Offset((sh.x + hip.x) * 0.5f + px(14f), sh.y - px(6f)), 9f, facingDir = 1f)
        }

        AnimType.STRETCH_BICEP -> {
            // Palm flat on wall behind, chest rotated away stretching bicep & front shoulder!
            val wallX = boxLeft + w * 0.25f
            scope.drawLine(equipDark, Offset(wallX, boxTop + h * 0.12f), Offset(wallX, floorY), strokeWidth = px(8f))
            val sway = sin(rawPhase * 2f * PI).toFloat() * 0.015f
            val ankle = Offset(boxLeft + w * 0.54f, floorY - px(6f))
            val hip = pt(0.53f + sway, 0.54f)
            val sh = pt(0.52f + sway, 0.32f)
            val palm = Offset(wallX + px(2f), boxTop + h * 0.35f)
            limb(hip, ankle, 11.5f, skinNear)
            footOnFloor(ankle, dir = 1f)
            limb(hip, sh, 14.5f, Color(0xFF475569))
            limb(sh, palm, 9f, skinNear, glow) // stretched straight bicep line!
            head(Offset(sh.x + px(2f), sh.y - px(16f)), 9.5f, facingDir = 1f)
        }

        AnimType.STRETCH_SHOULDER -> {
            // Front view cross-body shoulder stretch (one arm straight across chest, opposite forearm hugging elbow)
            val sway = sin(rawPhase * 2f * PI).toFloat() * 0.012f
            val ankleL = Offset(boxLeft + w * 0.45f, floorY - px(6f))
            val ankleR = Offset(boxLeft + w * 0.55f, floorY - px(6f))
            val shL = pt(0.41f, 0.33f); val shR = pt(0.59f, 0.33f)
            val hip = pt(0.50f, 0.56f)
            limb(pt(0.45f, 0.56f), ankleL, 10.5f, skinNear)
            limb(pt(0.55f, 0.56f), ankleR, 10.5f, skinNear)
            footOnFloor(ankleL, dir = -0.3f); footOnFloor(ankleR, dir = 0.3f)
            limb(hip, pt(0.50f, 0.33f), 17f, Color(0xFF475569))
            // Right arm pulled straight across to left
            val acrossHand = pt(0.30f - sway, 0.37f)
            limb(shR, acrossHand, 9f, skinNear, glow)
            // Left forearm hooking across elbow vertically
            limb(shL, pt(0.41f, 0.47f), 8f, skinFar)
            limb(pt(0.41f, 0.47f), pt(0.44f - sway, 0.28f), 7.5f, skinNear)
            scope.drawCircle(accent.copy(alpha = 0.8f * glow), px(9f), shR)
            head(pt(0.50f, 0.21f), 9.5f)
        }

        AnimType.STRETCH_HAMSTRING -> {
            // Straight front leg heel down, toes UP, hinged flat back toward shin!
            val sway = sin(rawPhase * 2f * PI).toFloat() * 0.018f
            val backFoot = Offset(boxLeft + w * 0.36f, floorY - px(6f))
            val frontHeel = Offset(boxLeft + w * 0.63f, floorY - px(6f))
            val hip = pt(0.38f, 0.49f)
            val sh = pt(0.59f + sway, 0.40f + sway)
            limb(hip, backFoot, 11.5f, skinFar)
            footOnFloor(backFoot, dir = 1f, color = skinFar)
            limb(hip, frontHeel, 12.5f, skinNear, glow) // hamstring blazing glow!
            scope.drawLine(skinNear, frontHeel, Offset(frontHeel.x + px(13f), frontHeel.y - px(9f)), strokeWidth = px(6f), cap = StrokeCap.Round) // toes flexed up!
            limb(hip, sh, 14.5f, Color(0xFF475569))
            limb(sh, pt(0.60f + sway, 0.62f), 8f, skinNear)
            head(Offset(sh.x + px(11f), sh.y - px(9f)), 9f, facingDir = 1f)
        }

        AnimType.STRETCH_CHEST -> {
            // Doorway/rack 90° elbow braced on vertical frame, chest opening forward!
            val postX = boxLeft + w * 0.36f
            scope.drawLine(equipDark, Offset(postX, boxTop + h * 0.12f), Offset(postX, floorY), strokeWidth = px(7f))
            val lean = lerp(0f, 0.045f)
            val sh = pt(0.49f + lean, 0.33f)
            val hip = pt(0.49f + lean * 0.5f, 0.56f)
            val ankle = Offset(boxLeft + w * 0.50f, floorY - px(6f))
            limb(hip, ankle, 11.5f, skinNear); footOnFloor(ankle, dir = 1f)
            limb(hip, sh, 15.5f, Color(0xFF475569), glow) // pec opening stretch!
            limb(sh, Offset(postX, boxTop + h * 0.33f), 8.5f, skinNear, glow * 0.7f)
            limb(Offset(postX, boxTop + h * 0.33f), Offset(postX, boxTop + h * 0.19f), 7.5f, skinNear)
            head(Offset(sh.x + px(2f), sh.y - px(16f)), 9.5f, facingDir = 1f)
        }

        AnimType.STRETCH_TRICEP -> {
            // Front view overhead tricep stretch — hand tucked behind neck, opposite hand gently nudging elbow!
            val pull = lerp(0f, 0.02f)
            val ankleL = Offset(boxLeft + w * 0.45f, floorY - px(6f))
            val ankleR = Offset(boxLeft + w * 0.55f, floorY - px(6f))
            val hip = pt(0.50f, 0.56f)
            val shL = pt(0.41f, 0.34f); val shR = pt(0.59f, 0.34f)
            limb(pt(0.45f, 0.56f), ankleL, 10.5f, skinNear); limb(pt(0.55f, 0.56f), ankleR, 10.5f, skinNear)
            footOnFloor(ankleL, dir = -0.3f); footOnFloor(ankleR, dir = 0.3f)
            limb(hip, pt(0.50f, 0.34f), 17f, Color(0xFF475569))
            // Target elbow HIGH behind head
            val elHigh = pt(0.55f - pull, 0.14f)
            limb(shR, elHigh, 9.5f, skinNear, glow)
            limb(elHigh, pt(0.49f - pull, 0.28f), 8f, skinNear, glow)
            // Opposite arm reaching overhead to gently press elbow
            limb(shL, pt(0.42f, 0.18f), 7.5f, skinFar)
            limb(pt(0.42f, 0.18f), elHigh, 7f, skinNear)
            head(pt(0.50f, 0.24f), 9.5f)
        }

        AnimType.STRETCH_HIP_FLEXOR -> {
            // True half-kneeling lunge: back knee resting on yoga mat, front knee 90°, upright torso leaning forward!
            scope.drawLine(equipDark, pt(0.22f, 0.84f), pt(0.56f, 0.84f), strokeWidth = px(6f), cap = StrokeCap.Round) // mat!
            val shift = lerp(0f, 0.055f)
            val kneeB = pt(0.35f, 0.81f)
            val footB = pt(0.23f, 0.82f)
            val hip = pt(0.41f + shift, 0.55f)
            val sh = pt(0.41f + shift, 0.32f)
            val kneeF = pt(0.64f + shift * 0.4f, 0.60f)
            val footF = Offset(boxLeft + w * 0.66f, floorY - px(6f))
            limb(hip, kneeB, 11.5f, skinFar, glow) // front hip flexor stretch!
            limb(kneeB, footB, 9f, skinFar)
            limb(hip, kneeF, 12.5f, skinNear); limb(kneeF, footF, 10f, skinNear)
            footOnFloor(footF, dir = 1f)
            limb(hip, sh, 15f, Color(0xFF475569))
            limb(sh, pt(0.41f + shift, 0.50f), 7.5f, skinNear)
            head(Offset(sh.x + px(1f), sh.y - px(16f)), 9.5f, facingDir = 1f)
        }

        AnimType.STRETCH_QUAD -> {
            // Standing tall holding rack post, other hand pulling ankle cleanly to glute!
            val postX = boxLeft + w * 0.68f
            scope.drawLine(equipDark, Offset(postX, boxTop + h * 0.16f), Offset(postX, floorY), strokeWidth = px(6f))
            val ankleStand = Offset(boxLeft + w * 0.50f, floorY - px(6f))
            val hip = pt(0.50f, 0.54f)
            val sh = pt(0.50f, 0.31f)
            limb(hip, ankleStand, 11.5f, skinFar); footOnFloor(ankleStand, dir = 1f, color = skinFar)
            limb(sh, Offset(postX, boxTop + h * 0.38f), 7.5f, skinFar)
            val kneeBent = pt(0.49f, 0.72f)
            val pulledAnkle = pt(0.36f, 0.59f)
            limb(hip, kneeBent, 12f, skinNear, glow) // quad stretch glow!
            limb(kneeBent, pulledAnkle, 9.5f, skinNear)
            limb(sh, pt(0.41f, 0.49f), 8f, skinNear)
            limb(pt(0.41f, 0.49f), pulledAnkle, 7.5f, skinNear)
            limb(hip, sh, 15f, Color(0xFF475569))
            head(Offset(sh.x + px(1f), sh.y - px(16f)), 9.5f, facingDir = 1f)
        }

        AnimType.STRETCH_CALF -> {
            // Runner's wall calf stretch: both hands pushing wall, back leg straight with heel glued FLAT on floor!
            val wallX = boxLeft + w * 0.74f
            scope.drawLine(equipDark, Offset(wallX, boxTop + h * 0.12f), Offset(wallX, floorY), strokeWidth = px(8f))
            val lean = lerp(0f, 0.03f)
            val backHeel = Offset(boxLeft + w * 0.27f, floorY - px(6f))
            val frontFoot = Offset(boxLeft + w * 0.56f, floorY - px(6f))
            val hip = pt(0.45f + lean, 0.49f)
            val sh = pt(0.58f + lean, 0.31f)
            val kneeF = pt(0.59f + lean, 0.62f)
            limb(hip, backHeel, 12f, skinNear, glow) // straight back calf stretch!
            footOnFloor(backHeel, dir = 1f)
            limb(hip, kneeF, 11.5f, skinFar); limb(kneeF, frontFoot, 9.5f, skinFar)
            footOnFloor(frontFoot, dir = 1f, color = skinFar)
            limb(hip, sh, 14.5f, Color(0xFF475569))
            limb(sh, Offset(wallX - px(2f), boxTop + h * 0.32f), 8.5f, skinNear)
            head(Offset(sh.x + px(8f), sh.y - px(14f)), 9.2f, facingDir = 1f)
        }

        AnimType.CARDIO_WALK_JOG -> {
            val tilt = (cardioInclinePct.coerceIn(0f, 12f) / 12f) * 0.085f
            val deckL = pt(0.18f, 0.79f + tilt * 0.2f)
            val deckR = pt(0.82f, 0.79f - tilt)
            scope.drawLine(equipDark, deckL, deckR, strokeWidth = px(11f), cap = StrokeCap.Round)
            // Moving belt ticks
            for (i in 0..5) {
                val frac = ((i / 6f) + rawPhase) % 1f
                val bx = lerp(deckR.x, deckL.x, frac)
                val by = lerp(deckR.y, deckL.y, frac)
                scope.drawCircle(accent.copy(alpha = 0.75f), px(2.4f), Offset(bx, by))
            }
            // Console post
            scope.drawLine(equip, deckR, pt(0.82f, 0.34f), strokeWidth = px(5f))
            scope.drawLine(equip, pt(0.75f, 0.34f), pt(0.85f, 0.30f), strokeWidth = px(7.5f), cap = StrokeCap.Round)

            // Stride kinematics with HEAD properly anchored directly to shoulder pixel offset!
            val a = rawPhase * 2f * PI.toFloat()
            val bounce = if (cardioIsJog) -kotlin.math.abs(sin(a)) * 0.038f else -kotlin.math.abs(sin(a)) * 0.012f
            val hip = pt(0.49f, 0.50f - tilt * 0.45f + bounce)
            val lean = if (cardioIsJog) 0.055f else 0.025f
            val sh = pt(0.49f + lean, 0.29f - tilt * 0.45f + bounce)
            val amp = if (cardioIsJog) 0.16f else 0.105f
            val deckYAtCenter = lerp(deckL.y, deckR.y, 0.5f) - px(7f)
            val f1 = Offset(boxLeft + w * (0.49f + sin(a) * amp), deckYAtCenter - kotlin.math.max(0f, cos(a)) * px(if (cardioIsJog) 16f else 6f))
            val f2 = Offset(boxLeft + w * (0.49f - sin(a) * amp), deckYAtCenter - kotlin.math.max(0f, -cos(a)) * px(if (cardioIsJog) 16f else 6f))
            val k1 = Offset((hip.x + f1.x) * 0.5f + px(9f), (hip.y + f1.y) * 0.5f - px(5f))
            val k2 = Offset((hip.x + f2.x) * 0.5f + px(7f), (hip.y + f2.y) * 0.5f - px(4f))
            limb(hip, k2, 10.5f, skinFar); limb(k2, f2, 8.5f, skinFar)
            limb(hip, sh, 13.5f, Color(0xFF475569), if (cardioIsJog) 0.72f else 0.35f)
            limb(sh, Offset(sh.x - sin(a) * px(20f), sh.y + px(28f)), 8f, skinNear)
            limb(hip, k1, 11.5f, skinNear, if (cardioIsJog) 0.85f else 0.45f); limb(k1, f1, 9f, skinNear)
            // FIXED HEAD: anchored strictly to shoulder!
            head(Offset(sh.x + px(2f), sh.y - px(15f)), 9.5f, facingDir = 1f)
        }

        AnimType.CARDIO_BIKE -> {
            // Stationary bike frame + saddle + handlebars + both legs pedaling cleanly!
            val crank = pt(0.51f, 0.72f)
            val flywheel = pt(0.71f, 0.71f)
            scope.drawCircle(equipDark, px(22f), flywheel, style = Stroke(px(4f)))
            scope.drawLine(equipDark, pt(0.37f, 0.53f), crank, strokeWidth = px(5f), cap = StrokeCap.Round)
            scope.drawLine(equipDark, crank, flywheel, strokeWidth = px(4f))
            scope.drawLine(equipDark, pt(0.69f, 0.38f), flywheel, strokeWidth = px(5f), cap = StrokeCap.Round)
            scope.drawLine(bench, pt(0.33f, 0.53f), pt(0.42f, 0.53f), strokeWidth = px(7f), cap = StrokeCap.Round) // saddle
            scope.drawLine(equip, pt(0.65f, 0.38f), pt(0.73f, 0.35f), strokeWidth = px(6f), cap = StrokeCap.Round) // bars
            scope.drawCircle(accent.copy(alpha = 0.65f), px(11f), crank, style = Stroke(px(2.4f)))
            val a = rawPhase * 2f * PI.toFloat()
            val p1 = Offset(crank.x + cos(a) * px(15f), crank.y + sin(a) * px(15f))
            val p2 = Offset(crank.x - cos(a) * px(15f), crank.y - sin(a) * px(15f))
            val hip = pt(0.39f, 0.49f)
            val sh = pt(0.55f, 0.31f)
            val k1 = Offset((hip.x + p1.x) * 0.5f + px(13f), (hip.y + p1.y) * 0.5f - px(9f))
            val k2 = Offset((hip.x + p2.x) * 0.5f + px(13f), (hip.y + p2.y) * 0.5f - px(9f))
            limb(hip, k2, 10.5f, skinFar); limb(k2, p2, 8.5f, skinFar)
            limb(hip, sh, 13.5f, Color(0xFF475569))
            limb(sh, pt(0.68f, 0.37f), 8f, skinNear)
            limb(hip, k1, 11.5f, skinNear, 0.7f); limb(k1, p1, 9f, skinNear)
            head(Offset(sh.x + px(4f), sh.y - px(15f)), 9.5f, facingDir = 1f)
        }

        AnimType.CARDIO_ELLIPTICAL -> {
            // Frame + twin gliding foot rails + handles + head anchored directly to shoulder!
            val a = rawPhase * 2f * PI.toFloat()
            val basePost = pt(0.71f, 0.76f)
            scope.drawLine(equipDark, basePost, pt(0.70f, 0.34f), strokeWidth = px(6f), cap = StrokeCap.Round)
            scope.drawLine(equipDark, pt(0.28f, 0.79f), pt(0.76f, 0.79f), strokeWidth = px(6f), cap = StrokeCap.Round)
            val hip = pt(0.47f, 0.49f)
            val sh = pt(0.51f, 0.28f)
            val cCenter = pt(0.48f, 0.74f)
            val f1 = Offset(cCenter.x + cos(a) * px(26f), cCenter.y + sin(a) * px(9f))
            val f2 = Offset(cCenter.x - cos(a) * px(26f), cCenter.y - sin(a) * px(9f))
            val k1 = Offset((hip.x + f1.x) * 0.5f + px(8f), (hip.y + f1.y) * 0.5f)
            val k2 = Offset((hip.x + f2.x) * 0.5f + px(8f), (hip.y + f2.y) * 0.5f)
            val h1 = Offset(boxLeft + w * 0.67f - cos(a) * px(12f), boxTop + h * 0.33f)
            limb(hip, k2, 10.5f, skinFar); limb(k2, f2, 8.5f, skinFar)
            limb(hip, sh, 13.5f, Color(0xFF475569), 0.45f)
            limb(sh, h1, 8f, skinNear, 0.45f)
            scope.drawLine(equip, Offset(h1.x, h1.y - px(6f)), f1, strokeWidth = px(3f), cap = StrokeCap.Round)
            limb(hip, k1, 11.5f, skinNear, 0.7f); limb(k1, f1, 9f, skinNear)
            head(Offset(sh.x + px(3f), sh.y - px(15f)), 9.5f, facingDir = 1f)
        }
    }
}
