package com.attan.forge.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.theme.splitAccentColor
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.db.SetLogEntity
import com.attan.forge.data.model.ExerciseGuide

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailSheet(
    guide: ExerciseGuide,
    currentWeightKg: Float? = null,
    selectedVariation: String? = null,
    progressionRule: String? = null,
    recentSets: List<SetLogEntity> = emptyList(),
    elbowScore: Int? = null,
    onSelectVariation: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = splitAccentColor(
        when (guide.category) {
            "PULL", "FOREARM" -> "PULL"
            "PUSH" -> "PUSH"
            "LEGS", "CORE" -> "LEGS"
            else -> "REST"
        },
        ForgeTheme.colors,
    )
    var showPlateCalc by remember { mutableStateOf(false) }
    var activeAnimType by remember(guide, selectedVariation) {
        mutableStateOf(
            guide.variations.firstOrNull { it.label == selectedVariation }?.animType ?: guide.animType
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ForgeTheme.colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ForgePillBadge(guide.category, accent)
                    ForgePillBadge(guide.equipment.label, ForgeTheme.colors.textSecondary)
                }
                if (guide.equipment.barWeightKg != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ForgeTheme.colors.lime.copy(alpha = 0.16f))
                            .border(1.dp, ForgeTheme.colors.lime.copy(alpha = 0.4f), RoundedCornerShape(50))
                            .clickable { showPlateCalc = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FitnessCenter, null, tint = ForgeTheme.colors.lime, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Plates", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                guide.name,
                style = MaterialTheme.typography.headlineLarge,
                color = ForgeTheme.colors.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                guide.beginnerOneLiner,
                style = MaterialTheme.typography.bodyLarge,
                color = ForgeTheme.colors.textSecondary,
            )

            Spacer(Modifier.height(14.dp))

            // ★ Interactive Animation Stage
            ExerciseAnimationStage(
                animType = activeAnimType,
                accentColor = accent,
                height = 240.dp,
                showControls = true,
            )

            // Elbow / Tendon Guardrail Warning
            if (guide.isTendonSensitive || (elbowScore != null && elbowScore <= 5 && guide.category in setOf("PULL", "FOREARM"))) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ForgeTheme.colors.danger.copy(alpha = 0.12f))
                        .border(1.dp, ForgeTheme.colors.danger.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = ForgeTheme.colors.danger, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Elbow & Tendon Safety", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.danger)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            guide.tendonNote ?: "Your recent elbow check is $elbowScore/10. Keep 2–3 reps in reserve and avoid jerking.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForgeTheme.colors.textPrimary,
                        )
                    }
                }
            }

            // Tempo & Breathing quick strip
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ForgeCard(
                    modifier = Modifier.weight(1f),
                    containerColor = ForgeTheme.colors.surfaceElevated,
                    contentPadding = 12.dp,
                    cornerRadius = 16.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("TEMPO", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(guide.tempoLabel, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ForgeTheme.colors.textPrimary)
                }
                ForgeCard(
                    modifier = Modifier.weight(1.4f),
                    containerColor = ForgeTheme.colors.surfaceElevated,
                    contentPadding = 12.dp,
                    cornerRadius = 16.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Air, null, tint = ForgeTheme.colors.pullCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("BREATHING", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(guide.breathingCue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ForgeTheme.colors.textPrimary)
                }
            }

            // Variations selector
            if (guide.variations.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("Variations / Upgrades", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    guide.variations.forEach { v ->
                        val sel = selectedVariation == v.label || (selectedVariation == null && v == guide.variations.first())
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) accent.copy(alpha = 0.2f) else ForgeTheme.colors.surfaceElevated)
                                .border(1.dp, if (sel) accent else ForgeTheme.colors.border, RoundedCornerShape(14.dp))
                                .clickable {
                                    activeAnimType = v.animType ?: guide.animType
                                    onSelectVariation?.invoke(v.label)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(v.label, style = MaterialTheme.typography.labelLarge, color = if (sel) accent else ForgeTheme.colors.textPrimary)
                                Text(v.note, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // Setup Steps
            Spacer(Modifier.height(18.dp))
            Text("30-Second Setup", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            guide.setupSteps.forEachIndexed { idx, step ->
                Row(modifier = Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${idx + 1}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(step, style = MaterialTheme.typography.bodyLarge, color = ForgeTheme.colors.textPrimary)
                }
            }

            // Form Cues
            Spacer(Modifier.height(16.dp))
            Text("Form Cues", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            guide.formCues.forEach { cue ->
                Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = ForgeTheme.colors.success, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(cue, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textPrimary)
                }
            }

            // Common mistakes
            Spacer(Modifier.height(16.dp))
            Text("Watch Out For", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            guide.commonMistakes.forEach { mistake ->
                Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ForgeTheme.colors.danger)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(mistake, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)
                }
            }

            // Progression rule
            if (!progressionRule.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                ForgeCard(
                    containerColor = ForgeTheme.colors.gold.copy(alpha = 0.10f),
                    borderColor = ForgeTheme.colors.gold.copy(alpha = 0.35f),
                    cornerRadius = 16.dp,
                    contentPadding = 12.dp,
                ) {
                    Text("PROGRESSION RULE", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.gold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text(progressionRule, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textPrimary)
                }
            }

            // Muscle Map (Front + Back)
            Spacer(Modifier.height(18.dp))
            Text("Muscles Worked", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            MuscleMapCard(
                primaryMuscles = guide.primaryMuscles,
                secondaryMuscles = guide.secondaryMuscles,
                accentColor = accent,
            )

            // Recent History & Best e1RM
            if (recentSets.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                val bestE1rm = recentSets.maxOfOrNull {
                    FormatUtils.estimate1RM(it.weightKg ?: 0f, it.reps ?: 0)
                } ?: 0f
                Text("Your Recent Logs", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                if (bestE1rm > 0f) {
                    Text(
                        "Best estimated 1RM: ${FormatUtils.formatWeight(bestE1rm)} kg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ForgeTheme.colors.lime,
                    )
                }
                Spacer(Modifier.height(8.dp))
                recentSets.groupBy { it.date }.entries.take(4).forEach { (date, sets) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ForgeTheme.colors.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(FormatUtils.shortDate(date), style = MaterialTheme.typography.labelMedium, color = ForgeTheme.colors.textSecondary)
                        Text(
                            sets.joinToString(" · ") { s ->
                                "${FormatUtils.formatWeight(s.weightKg)}kg×${s.durationSec?.let { "${it}s" } ?: s.reps ?: 0}"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = ForgeTheme.colors.textPrimary,
                        )
                    }
                }
            }
        }
    }

    if (showPlateCalc && guide.equipment.barWeightKg != null) {
        PlateCalculatorSheet(
            initialTargetKg = currentWeightKg ?: (guide.equipment.barWeightKg + 20f),
            defaultBarKg = guide.equipment.barWeightKg,
            onDismiss = { showPlateCalc = false },
        )
    }
}
