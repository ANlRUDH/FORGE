package com.attan.forge.ui.screens.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.ui.components.ForgeBarChart
import com.attan.forge.ui.components.ForgeCard
import com.attan.forge.ui.components.ForgeLineChart
import com.attan.forge.ui.components.ForgePillBadge
import com.attan.forge.ui.viewmodel.MainUiState

@Composable
fun ProgressScreen(
    state: MainUiState,
    onOpenPhotoStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logsAsc = remember(state.dailyLogs) { state.dailyLogs.sortedBy { it.date } }
    val weightVals = logsAsc.map { it.morningWeightKg }
    val rollingVals = logsAsc.map { state.rollingWeightMap[FormatUtils.parseDate(it.date)] }
    val weightLabels = logsAsc.map { FormatUtils.monthDay(it.date) }

    val startWt = weightVals.filterNotNull().firstOrNull()
    val latestWt = weightVals.filterNotNull().lastOrNull()
    val wtDelta = if (startWt != null && latestWt != null && weightVals.count { it != null } >= 2) latestWt - startWt else null

    val liftOptions = listOf(
        "deadlift", "flat_bench_press", "leg_press", "overhead_press",
        "bicep_curl", "hammer_curl", "overhead_tricep_ext",
        "reverse_ez_curl", "wrist_curl", "strap_pronation",
    )
    var selectedLiftId by remember { mutableStateOf("deadlift") }
    val selectedLiftSets = remember(state.allSets, selectedLiftId) {
        state.allSets.filter { it.exerciseId == selectedLiftId && it.completed && !it.isWarmup }
            .groupBy { it.date }
            .toSortedMap()
            .map { (date, list) ->
                date to list.maxOf { FormatUtils.estimate1RM(it.weightKg ?: 0f, it.reps ?: 0) }
            }
    }
    val unlockedIds = remember(state.achievements) { state.achievements.map { it.id }.toSet() }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(ForgeTheme.colors.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("EVOLUTION", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime, fontWeight = FontWeight.Bold)
            Text("Progress & Trophies", style = MaterialTheme.typography.displayMedium, color = ForgeTheme.colors.textPrimary)
        }

        // KPI 4-tile grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("WORKOUTS", "${state.totalWorkoutsCompleted}", ForgeTheme.colors.lime, Modifier.weight(1f))
                    KpiTile("TOTAL LIFTED", FormatUtils.formatVolume(state.totalVolumeKg), ForgeTheme.colors.pullCyan, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("WEIGHT DELTA", FormatUtils.formatSigned(wtDelta, " kg"), ForgeTheme.colors.pushOrange, Modifier.weight(1f))
                    KpiTile("ELBOW SCORE", state.latestElbowScore?.let { "$it/10" } ?: "—", if ((state.latestElbowScore ?: 10) <= 5) ForgeTheme.colors.danger else ForgeTheme.colors.success, Modifier.weight(1f))
                }
            }
        }

        // Progress Photo Studio Entry Card
        item {
            ForgeCard(
                borderColor = ForgeTheme.colors.legsViolet.copy(alpha = 0.5f),
                containerColor = ForgeTheme.colors.legsViolet.copy(alpha = 0.10f),
                onClick = onOpenPhotoStudio,
                contentPadding = 16.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(ForgeTheme.colors.legsViolet.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, tint = ForgeTheme.colors.legsViolet, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Progress Photo Studio", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                        Text(
                            "${state.photos.size} shots saved · 6-Pose Ghost Overlay Camera & Slider Compare",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForgeTheme.colors.textSecondary,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = ForgeTheme.colors.legsViolet)
                }
            }
        }

        // Weight + 7-Day Rolling Average Chart
        item {
            ForgeCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Body Weight & 7-Day Avg", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                        Text("Lime: daily fasted · Cyan: 7-day trend", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                ForgeLineChart(
                    primaryValues = weightVals,
                    secondaryValues = rollingVals,
                    primaryColor = ForgeTheme.colors.lime,
                    secondaryColor = ForgeTheme.colors.pullCyan,
                    xLabels = weightLabels,
                )
            }
        }

        // Body Measurements Snapshot (Waist, Arms, Forearms deltas)
        if (state.measurements.isNotEmpty()) {
            item {
                val baseM = state.measurements.first()
                val latestM = state.measurements.last()
                val hasDelta = state.measurements.size >= 2
                ForgeCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tape Measurements", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                        ForgePillBadge(latestM.milestone, ForgeTheme.colors.restTeal)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MeasureStat("Waist", latestM.waistCm, if (hasDelta) baseM.waistCm else null, lowerIsBetter = true)
                        MeasureStat("Arm R", latestM.upperArmRightCm, if (hasDelta) baseM.upperArmRightCm else null, lowerIsBetter = false)
                        MeasureStat("Arm L", latestM.upperArmLeftCm, if (hasDelta) baseM.upperArmLeftCm else null, lowerIsBetter = false)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MeasureStat("Forearm R", latestM.forearmRightCm, if (hasDelta) baseM.forearmRightCm else null, lowerIsBetter = false)
                        MeasureStat("Forearm L", latestM.forearmLeftCm, if (hasDelta) baseM.forearmLeftCm else null, lowerIsBetter = false)
                        MeasureStat("Chest", latestM.chestCm, if (hasDelta) baseM.chestCm else null, lowerIsBetter = false)
                    }
                }
            }
        }

        // Lift Strength (e1RM) Progression Chart
        item {
            ForgeCard {
                Text("Lift Strength Curve (Est. 1RM)", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    liftOptions.forEach { id ->
                        val g = WorkoutPlanSeed.EXERCISE_GUIDES[id] ?: return@forEach
                        val sel = id == selectedLiftId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) ForgeTheme.colors.pushOrange else ForgeTheme.colors.surfaceElevated)
                                .clickable { selectedLiftId = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(g.shortName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ForgeLineChart(
                    primaryValues = selectedLiftSets.map { it.second },
                    primaryColor = ForgeTheme.colors.pushOrange,
                    xLabels = selectedLiftSets.map { FormatUtils.monthDay(it.first) },
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                )
            }
        }

        // Protein Adherence & Sleep Bar Charts
        item {
            val recent7 = logsAsc.takeLast(7)
            ForgeCard {
                Text("Protein Adherence (Target: ${state.prefs.targetProteinG}g)", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                if (recent7.any { it.proteinG != null }) {
                    ForgeBarChart(
                        values = recent7.map { (it.proteinG ?: 0).toFloat() },
                        targetValue = state.prefs.targetProteinG.toFloat(),
                        barColor = ForgeTheme.colors.pullCyan,
                        labels = recent7.map { FormatUtils.dayAbbr(it.date) },
                    )
                } else {
                    Text("Log protein in the Daily Log tab to see adherence bars.", style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textMuted)
                }
            }
        }

        // Trophy Case (Achievements)
        item {
            ForgeCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = ForgeTheme.colors.gold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Trophy Case", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                    }
                    ForgePillBadge("${unlockedIds.size}/${WorkoutPlanSeed.ACHIEVEMENTS.size}", ForgeTheme.colors.gold)
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkoutPlanSeed.ACHIEVEMENTS.forEach { spec ->
                        val unlocked = spec.id in unlockedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (unlocked) ForgeTheme.colors.gold.copy(alpha = 0.12f) else ForgeTheme.colors.surfaceElevated)
                                .border(1.dp, if (unlocked) ForgeTheme.colors.gold.copy(alpha = 0.45f) else ForgeTheme.colors.borderSubtle, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape)
                                    .background(if (unlocked) ForgeTheme.colors.gold else ForgeTheme.colors.surfaceHighlight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                    null,
                                    tint = if (unlocked) ForgeTheme.colors.onLime else ForgeTheme.colors.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) ForgeTheme.colors.textPrimary else ForgeTheme.colors.textSecondary)
                                Text(spec.description, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                            }
                            Text("+${spec.xpReward} XP", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = if (unlocked) ForgeTheme.colors.gold else ForgeTheme.colors.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    ForgeCard(modifier = modifier, contentPadding = 14.dp, cornerRadius = 18.dp) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = accent, maxLines = 1)
    }
}

@Composable
private fun MeasureStat(label: String, latest: Float?, baseline: Float?, lowerIsBetter: Boolean) {
    val delta = if (latest != null && baseline != null) latest - baseline else null
    val deltaColor = when {
        delta == null || kotlin.math.abs(delta) < 0.05f -> ForgeTheme.colors.textMuted
        (lowerIsBetter && delta < 0f) || (!lowerIsBetter && delta > 0f) -> ForgeTheme.colors.success
        else -> ForgeTheme.colors.gold
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(90.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
        Text(
            latest?.let { "${FormatUtils.formatWeight(it)} cm" } ?: "—",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = ForgeTheme.colors.textPrimary,
        )
        if (delta != null) {
            Text(
                FormatUtils.formatSigned(delta, " cm"),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = deltaColor,
            )
        }
    }
}
