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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorSheet(
    initialTargetKg: Float,
    defaultBarKg: Float = 20f,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetKg by remember { mutableFloatStateOf(initialTargetKg.coerceAtLeast(defaultBarKg)) }
    var barKg by remember { mutableFloatStateOf(defaultBarKg) }
    val load = FormatUtils.calculatePlates(targetKg, barKg)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ForgeTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Plate Calculator",
                style = MaterialTheme.typography.headlineMedium,
                color = ForgeTheme.colors.textPrimary,
            )
            Text(
                "No gym math — load this on EACH side",
                style = MaterialTheme.typography.bodyMedium,
                color = ForgeTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(16.dp))

            // Bar selector chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(20f to "20kg Olympic", 15f to "15kg Bar", 10f to "10kg EZ").forEach { (w, lbl) ->
                    val selected = barKg == w
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) ForgeTheme.colors.lime else ForgeTheme.colors.surfaceElevated)
                            .border(1.dp, if (selected) ForgeTheme.colors.lime else ForgeTheme.colors.border, RoundedCornerShape(50))
                            .clickable { barKg = w }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            lbl,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Target weight stepper
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StepperButton("-5") { targetKg = (targetKg - 5f).coerceAtLeast(barKg) }
                StepperButton("-2.5") { targetKg = (targetKg - 2.5f).coerceAtLeast(barKg) }
                OdometerText("${FormatUtils.formatWeight(targetKg)} kg", color = ForgeTheme.colors.lime, fontSize = 28.sp)
                StepperButton("+2.5") { targetKg += 2.5f }
                StepperButton("+5") { targetKg += 5f }
            }

            Spacer(Modifier.height(22.dp))

            // Visual barbell half-sleeve graphic
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ForgeTheme.colors.surfaceElevated)
                    .padding(16.dp)
            ) {
                val cy = size.height / 2f
                // Shaft + collar
                drawRoundRect(
                    Color(0xFF94A3B8),
                    Offset(0f, cy - 8.dp.toPx()),
                    Size(size.width * 0.96f, 16.dp.toPx()),
                    CornerRadius(4.dp.toPx())
                )
                drawRoundRect(
                    Color(0xFFCBD5E1),
                    Offset(size.width * 0.14f, cy - 16.dp.toPx()),
                    Size(14.dp.toPx(), 32.dp.toPx()),
                    CornerRadius(3.dp.toPx())
                )
                var x = size.width * 0.14f + 18.dp.toPx()
                load.perSidePlates.forEach { plateKg ->
                    val (pw, ph, pcol) = plateVisual(plateKg)
                    val wPx = pw.dp.toPx()
                    val hPx = ph.dp.toPx()
                    drawRoundRect(
                        pcol,
                        Offset(x, cy - hPx / 2f),
                        Size(wPx, hPx),
                        CornerRadius(4.dp.toPx())
                    )
                    x += wPx + 4.dp.toPx()
                }
            }

            Spacer(Modifier.height(16.dp))
            if (load.perSidePlates.isEmpty()) {
                Text(
                    "Empty ${FormatUtils.formatWeight(barKg)} kg bar — no plates needed!",
                    style = MaterialTheme.typography.titleMedium,
                    color = ForgeTheme.colors.textSecondary,
                )
            } else {
                Text(
                    "PER SIDE: " + load.perSidePlates
                        .groupingBy { it }
                        .eachCount()
                        .entries
                        .joinToString("  +  ") { (kg, count) -> "${count}× ${FormatUtils.formatWeight(kg)}kg" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = ForgeTheme.colors.textPrimary,
                )
                if (load.remainderKg > 0.05f) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Closest loadable total: ${FormatUtils.formatWeight(load.achievedTotalKg)} kg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ForgeTheme.colors.gold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ForgeTheme.colors.surfaceElevated)
            .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
    }
}

private fun plateVisual(kg: Float): Triple<Float, Float, Color> = when {
    kg >= 20f -> Triple(22f, 102f, Color(0xFF2563EB))
    kg >= 15f -> Triple(20f, 90f, Color(0xFFEAB308))
    kg >= 10f -> Triple(18f, 76f, Color(0xFF16A34A))
    kg >= 5f -> Triple(15f, 60f, Color(0xFFF1F5F9))
    kg >= 2.5f -> Triple(13f, 48f, Color(0xFFEF4444))
    else -> Triple(10f, 38f, Color(0xFF94A3B8))
}
