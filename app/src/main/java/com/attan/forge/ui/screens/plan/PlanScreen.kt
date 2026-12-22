package com.attan.forge.ui.screens.plan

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.attan.forge.core.theme.splitAccentColor
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.model.ExerciseGuide
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.ui.components.ExerciseDetailSheet
import com.attan.forge.ui.components.ForgeCard
import com.attan.forge.ui.components.ForgePillBadge
import com.attan.forge.ui.viewmodel.MainUiState
import java.time.LocalDate

private enum class PlanTab(val label: String) {
    SPLIT("6-Day Split"),
    CARDIO("Cardio Plan"),
    LIBRARY("Animations"),
}

@Composable
fun PlanScreen(
    state: MainUiState,
    onStartWorkout: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(PlanTab.SPLIT) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedGuide by remember { mutableStateOf<ExerciseGuide?>(null) }

    val days = remember(state.prefs.day5OhpFirst) { WorkoutPlanSeed.buildDays(state.prefs.day5OhpFirst) }
    val currentWeek = remember(state.prefs.planStartDate) {
        FormatUtils.planWeekNumberForDate(LocalDate.now(), FormatUtils.parseDate(state.prefs.planStartDate))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(ForgeTheme.colors.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("YOUR BLUEPRINT", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime, fontWeight = FontWeight.Bold)
            Text("Plan & Library", style = MaterialTheme.typography.displayMedium, color = ForgeTheme.colors.textPrimary)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ForgeTheme.colors.surface)
                    .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PlanTab.entries.forEach { tab ->
                    val sel = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.surface)
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }

        when (activeTab) {
            PlanTab.SPLIT -> {
                items(days, key = { it.dayNumber }) { day ->
                    val accent = splitAccentColor(day.splitKey, ForgeTheme.colors)
                    ForgeCard(borderColor = accent.copy(alpha = 0.35f), contentPadding = 15.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                ForgePillBadge(day.weekdayDefault.uppercase(), accent)
                                if (day.isArmPriority) ForgePillBadge("★ ARM PRIORITY", ForgeTheme.colors.gold)
                            }
                            if (!day.isRestDay) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(accent.copy(alpha = 0.16f))
                                        .clickable { onStartWorkout(day.dayNumber) }
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    Text("START", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(day.title, style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                        Text(day.subtitle, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)

                        if (!day.isRestDay) {
                            Spacer(Modifier.height(10.dp))
                            day.exercises.forEach { slot ->
                                val g = WorkoutPlanSeed.EXERCISE_GUIDES[slot.exerciseId]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedGuide = g }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        slot.orderLabel,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.width(26.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(slot.displayTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ForgeTheme.colors.textPrimary)
                                        Text("${slot.sets}×${slot.minReps}–${slot.maxReps}${if (slot.isTimedSeconds) "s" else ""} · ${slot.weightDisplayNote} · Rest ${slot.restLabel}", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                                    }
                                    Icon(Icons.Rounded.PlayCircleOutline, "Preview animation", tint = accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            PlanTab.CARDIO -> {
                item {
                    ForgeCard(containerColor = ForgeTheme.colors.pullCyan.copy(alpha = 0.08f), contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsRun, null, tint = ForgeTheme.colors.pullCyan, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "10-Week Progression from your Sheet: Jog/Interval Days = Days 2, 4, 5 · Low-Impact Zone 2 = Days 1, 3, 6 · Day 7 = Full Rest. No Stairmaster before Leg days!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ForgeTheme.colors.textPrimary,
                            )
                        }
                    }
                }
                items(WorkoutPlanSeed.CARDIO_WEEKS, key = { it.weekRangeLabel }) { cw ->
                    val isCurrent = currentWeek in cw.startWeek..cw.endWeek
                    ForgeCard(
                        borderColor = if (isCurrent) ForgeTheme.colors.lime else ForgeTheme.colors.border,
                        contentPadding = 15.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(cw.weekRangeLabel, style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                            ForgePillBadge(
                                text = if (isCurrent) "ACTIVE · ${cw.weeklyTotalLabel}" else cw.weeklyTotalLabel,
                                accent = if (isCurrent) ForgeTheme.colors.lime else ForgeTheme.colors.pullCyan,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Jog / Interval Days (D2, D4, D5)", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.pushOrange, fontWeight = FontWeight.Bold)
                        Text(cw.jogDayDescription, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("Low-Impact Zone 2 Days (D1, D3, D6)", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.restTeal, fontWeight = FontWeight.Bold)
                        Text(cw.lowImpactDescription, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Optional Finisher (D1, D2, D4, D5)", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted, fontWeight = FontWeight.Bold)
                        Text(cw.finisherDescription, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                    }
                }
            }

            PlanTab.LIBRARY -> {
                val filtered = WorkoutPlanSeed.EXERCISE_GUIDES.values.filter { g ->
                    (selectedCategory == "ALL" || g.category == selectedCategory) &&
                        (search.isBlank() ||
                            g.name.contains(search, ignoreCase = true) ||
                            g.primaryMuscles.any { it.label.contains(search, ignoreCase = true) } ||
                            g.equipment.label.contains(search, ignoreCase = true))
                }
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search exercises or muscles…", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Close,
                                    "Clear search",
                                    modifier = Modifier.clickable { search = "" },
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("ALL", "PULL", "PUSH", "LEGS", "FOREARM", "CORE").forEach { cat ->
                            val sel = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.surface)
                                    .border(1.dp, if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.border, RoundedCornerShape(50))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${filtered.size} animated exercises",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = ForgeTheme.colors.textMuted,
                    )
                }
                items(filtered, key = { it.id }) { guide ->
                    val accent = splitAccentColor(
                        when (guide.category) {
                            "PULL", "FOREARM" -> "PULL"
                            "PUSH" -> "PUSH"
                            else -> "LEGS"
                        },
                        ForgeTheme.colors,
                    )
                    ForgeCard(onClick = { selectedGuide = guide }, contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ForgePillBadge(guide.category, accent)
                                    ForgePillBadge(guide.equipment.label, ForgeTheme.colors.textMuted)
                                    if (guide.isTendonSensitive) ForgePillBadge("2 RIR", ForgeTheme.colors.danger)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(guide.name, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                                Text(guide.primaryMuscles.joinToString(" · ") { it.label }, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = accent)
                        }
                    }
                }
            }
        }
    }

    selectedGuide?.let { guide ->
        ExerciseDetailSheet(
            guide = guide,
            recentSets = state.allSets.filter { it.exerciseId == guide.id && it.completed && !it.isWarmup },
            elbowScore = state.latestElbowScore,
            onDismiss = { selectedGuide = null },
        )
    }
}
