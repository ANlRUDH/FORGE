package com.attan.forge.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.data.model.MuscleGroup

/**
 * Custom Front + Back vector anatomical Muscle Heatmap with subtle breathing pulse on primary muscles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleMapCard(
    primaryMuscles: List<MuscleGroup>,
    secondaryMuscles: List<MuscleGroup>,
    accentColor: Color = ForgeTheme.colors.lime,
    modifier: Modifier = Modifier,
) {
    val pulse by rememberInfiniteTransition(label = "muscle_pulse").animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_alpha",
    )
    val baseBody = if (ForgeTheme.colors.isDark) Color(0xFF232838) else Color(0xFFD6DCE8)
    val outline = if (ForgeTheme.colors.isDark) Color(0xFF394058) else Color(0xFFAEBACF)
    val secondaryColor = ForgeTheme.colors.pullCyan.copy(alpha = 0.65f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ForgeTheme.colors.surfaceElevated)
            .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(width = 112.dp, height = 212.dp)) {
                    drawBodySilhouette(
                        isFront = true,
                        base = baseBody,
                        outline = outline,
                        primary = primaryMuscles.toSet(),
                        secondary = secondaryMuscles.toSet(),
                        primaryColor = accentColor.copy(alpha = pulse),
                        secondaryColor = secondaryColor,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("FRONT", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(width = 112.dp, height = 212.dp)) {
                    drawBodySilhouette(
                        isFront = false,
                        base = baseBody,
                        outline = outline,
                        primary = primaryMuscles.toSet(),
                        secondary = secondaryMuscles.toSet(),
                        primaryColor = accentColor.copy(alpha = pulse),
                        secondaryColor = secondaryColor,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("BACK", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            primaryMuscles.forEach { m ->
                MuscleLegendChip(m.label, accentColor, isPrimary = true)
            }
            secondaryMuscles.forEach { m ->
                MuscleLegendChip(m.label, ForgeTheme.colors.pullCyan, isPrimary = false)
            }
        }
    }
}

@Composable
private fun MuscleLegendChip(label: String, color: Color, isPrimary: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = if (isPrimary) 0.16f else 0.10f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(
            label + if (isPrimary) "" else " · sec",
            fontSize = 10.sp,
            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
            color = if (isPrimary) color else ForgeTheme.colors.textSecondary,
        )
    }
}

private fun DrawScope.drawBodySilhouette(
    isFront: Boolean,
    base: Color,
    outline: Color,
    primary: Set<MuscleGroup>,
    secondary: Set<MuscleGroup>,
    primaryColor: Color,
    secondaryColor: Color,
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    fun col(vararg groups: MuscleGroup): Color {
        if (groups.any { it in primary }) return primaryColor
        if (groups.any { it in secondary }) return secondaryColor
        return base
    }

    // Head + Neck
    drawOval(base, Offset(cx - w * 0.10f, h * 0.02f), Size(w * 0.20f, h * 0.11f))
    drawRoundRect(base, Offset(cx - w * 0.048f, h * 0.125f), Size(w * 0.096f, h * 0.04f), CornerRadius(6f))

    // Traps (sculpted diamond)
    val trapPath = Path().apply {
        moveTo(cx - w * 0.18f, h * 0.175f)
        lineTo(cx - w * 0.05f, h * 0.138f)
        lineTo(cx + w * 0.05f, h * 0.138f)
        lineTo(cx + w * 0.18f, h * 0.175f)
        lineTo(cx + w * 0.12f, h * 0.215f)
        lineTo(cx - w * 0.12f, h * 0.215f)
        close()
    }
    drawPath(trapPath, col(MuscleGroup.TRAPS))

    // Torso athletic V-taper silhouette
    val torso = Path().apply {
        moveTo(cx - w * 0.23f, h * 0.175f)
        lineTo(cx + w * 0.23f, h * 0.175f)
        quadraticTo(cx + w * 0.19f, h * 0.31f, cx + w * 0.135f, h * 0.43f)
        lineTo(cx + w * 0.165f, h * 0.51f)
        lineTo(cx - w * 0.165f, h * 0.51f)
        lineTo(cx - w * 0.135f, h * 0.43f)
        quadraticTo(cx - w * 0.19f, h * 0.31f, cx - w * 0.23f, h * 0.175f)
        close()
    }
    drawPath(torso, base)
    drawPath(torso, outline.copy(alpha = 0.35f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f))

    if (isFront) {
        // Chest (left + right pecs)
        drawRoundRect(col(MuscleGroup.CHEST, MuscleGroup.UPPER_CHEST), Offset(cx - w * 0.185f, h * 0.19f), Size(w * 0.175f, h * 0.088f), CornerRadius(14f))
        drawRoundRect(col(MuscleGroup.CHEST, MuscleGroup.UPPER_CHEST), Offset(cx + w * 0.01f, h * 0.19f), Size(w * 0.175f, h * 0.088f), CornerRadius(14f))
        // Upper chest highlight strip
        if (MuscleGroup.UPPER_CHEST in primary || MuscleGroup.UPPER_CHEST in secondary) {
            drawRoundRect(col(MuscleGroup.UPPER_CHEST), Offset(cx - w * 0.175f, h * 0.188f), Size(w * 0.16f, h * 0.036f), CornerRadius(10f))
            drawRoundRect(col(MuscleGroup.UPPER_CHEST), Offset(cx + w * 0.015f, h * 0.188f), Size(w * 0.16f, h * 0.036f), CornerRadius(10f))
        }
        // Lats peek from front
        drawOval(col(MuscleGroup.LATS), Offset(cx - w * 0.195f, h * 0.275f), Size(w * 0.06f, h * 0.10f))
        drawOval(col(MuscleGroup.LATS), Offset(cx + w * 0.135f, h * 0.275f), Size(w * 0.06f, h * 0.10f))
        // Abs (3x2 grid)
        for (row in 0..2) {
            val ay = h * (0.29f + row * 0.056f)
            drawRoundRect(col(MuscleGroup.ABS), Offset(cx - w * 0.092f, ay), Size(w * 0.082f, h * 0.045f), CornerRadius(8f))
            drawRoundRect(col(MuscleGroup.ABS), Offset(cx + w * 0.010f, ay), Size(w * 0.082f, h * 0.045f), CornerRadius(8f))
        }
        // Quads
        drawRoundRect(col(MuscleGroup.QUADS), Offset(cx - w * 0.165f, h * 0.515f), Size(w * 0.145f, h * 0.205f), CornerRadius(24f))
        drawRoundRect(col(MuscleGroup.QUADS), Offset(cx + w * 0.02f, h * 0.515f), Size(w * 0.145f, h * 0.205f), CornerRadius(24f))
        // Calves / shins
        drawRoundRect(col(MuscleGroup.CALVES), Offset(cx - w * 0.145f, h * 0.74f), Size(w * 0.105f, h * 0.19f), CornerRadius(18f))
        drawRoundRect(col(MuscleGroup.CALVES), Offset(cx + w * 0.04f, h * 0.74f), Size(w * 0.105f, h * 0.19f), CornerRadius(18f))
    } else {
        // Upper back / Rhomboids
        drawRoundRect(col(MuscleGroup.UPPER_BACK), Offset(cx - w * 0.14f, h * 0.195f), Size(w * 0.28f, h * 0.095f), CornerRadius(16f))
        // Lats wings
        drawOval(col(MuscleGroup.LATS), Offset(cx - w * 0.195f, h * 0.245f), Size(w * 0.135f, h * 0.14f))
        drawOval(col(MuscleGroup.LATS), Offset(cx + w * 0.06f, h * 0.245f), Size(w * 0.135f, h * 0.14f))
        // Lower back
        drawRoundRect(col(MuscleGroup.LOWER_BACK), Offset(cx - w * 0.095f, h * 0.355f), Size(w * 0.19f, h * 0.088f), CornerRadius(12f))
        // Glutes
        drawOval(col(MuscleGroup.GLUTES), Offset(cx - w * 0.17f, h * 0.445f), Size(w * 0.16f, h * 0.105f))
        drawOval(col(MuscleGroup.GLUTES), Offset(cx + w * 0.01f, h * 0.445f), Size(w * 0.16f, h * 0.105f))
        // Hamstrings
        drawRoundRect(col(MuscleGroup.HAMSTRINGS), Offset(cx - w * 0.165f, h * 0.555f), Size(w * 0.14f, h * 0.17f), CornerRadius(22f))
        drawRoundRect(col(MuscleGroup.HAMSTRINGS), Offset(cx + w * 0.025f, h * 0.555f), Size(w * 0.14f, h * 0.17f), CornerRadius(22f))
        // Calves
        drawOval(col(MuscleGroup.CALVES), Offset(cx - w * 0.15f, h * 0.74f), Size(w * 0.112f, h * 0.13f))
        drawOval(col(MuscleGroup.CALVES), Offset(cx + w * 0.038f, h * 0.74f), Size(w * 0.112f, h * 0.13f))
        drawRoundRect(base, Offset(cx - w * 0.125f, h * 0.855f), Size(w * 0.068f, h * 0.085f), CornerRadius(10f))
        drawRoundRect(base, Offset(cx + w * 0.057f, h * 0.855f), Size(w * 0.068f, h * 0.085f), CornerRadius(10f))
    }

    // Shoulders (Delts)
    val deltCol = if (isFront) col(MuscleGroup.FRONT_DELT, MuscleGroup.SIDE_DELT) else col(MuscleGroup.REAR_DELT, MuscleGroup.SIDE_DELT)
    drawOval(deltCol, Offset(cx - w * 0.30f, h * 0.168f), Size(w * 0.12f, h * 0.085f))
    drawOval(deltCol, Offset(cx + w * 0.18f, h * 0.168f), Size(w * 0.12f, h * 0.085f))

    // Upper arms
    val armCol = if (isFront) col(MuscleGroup.BICEPS, MuscleGroup.BRACHIALIS) else col(MuscleGroup.TRICEPS)
    drawRoundRect(armCol, Offset(cx - w * 0.34f, h * 0.245f), Size(w * 0.095f, h * 0.125f), CornerRadius(16f))
    drawRoundRect(armCol, Offset(cx + w * 0.245f, h * 0.245f), Size(w * 0.095f, h * 0.125f), CornerRadius(16f))

    // Forearms (Highlight both flexors and extensors vividly since user prioritizes arm-wrestling!)
    val foreCol = if (isFront) col(MuscleGroup.FOREARMS_FLEXOR, MuscleGroup.FOREARMS_EXTENSOR) else col(MuscleGroup.FOREARMS_EXTENSOR, MuscleGroup.FOREARMS_FLEXOR)
    drawRoundRect(foreCol, Offset(cx - w * 0.385f, h * 0.365f), Size(w * 0.082f, h * 0.135f), CornerRadius(14f))
    drawRoundRect(foreCol, Offset(cx + w * 0.303f, h * 0.365f), Size(w * 0.082f, h * 0.135f), CornerRadius(14f))

    // Hands & feet stubs
    drawCircle(outline, w * 0.032f, Offset(cx - w * 0.355f, h * 0.515f))
    drawCircle(outline, w * 0.032f, Offset(cx + w * 0.355f, h * 0.515f))
    drawRoundRect(outline, Offset(cx - w * 0.155f, h * 0.935f), Size(w * 0.12f, h * 0.038f), CornerRadius(10f))
    drawRoundRect(outline, Offset(cx + w * 0.035f, h * 0.935f), Size(w * 0.12f, h * 0.038f), CornerRadius(10f))
}
