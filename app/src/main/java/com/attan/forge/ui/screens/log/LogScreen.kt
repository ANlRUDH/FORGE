package com.attan.forge.ui.screens.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.db.DailyLogEntity
import com.attan.forge.data.db.MeasurementEntity
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.ui.components.ForgeCard
import com.attan.forge.ui.components.ForgePillBadge
import com.attan.forge.ui.viewmodel.MainUiState
import java.time.LocalDate

private enum class LogTab(val label: String) {
    DAILY("Daily Check-In"),
    MEASURES("Measurements"),
    HISTORY("28-Day Sheet"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogScreen(
    state: MainUiState,
    onSaveDailyLog: (DailyLogEntity) -> Unit,
    onSaveMeasurement: (MeasurementEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(LogTab.DAILY) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val startDate = remember(state.prefs.planStartDate) { FormatUtils.parseDate(state.prefs.planStartDate) }

    val existingLog = remember(selectedDate, state.dailyLogs) {
        state.dailyLogs.firstOrNull { it.date == selectedDate.toString() }
    }

    var weightStr by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.morningWeightKg?.let { FormatUtils.formatWeight(it) } ?: "") }
    var sleepStr by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.sleepHrs?.let { FormatUtils.formatWeight(it) } ?: "") }
    var kcalStr by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.caloriesKcal?.toString() ?: "") }
    var protStr by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.proteinG?.toString() ?: "") }
    var stepsStr by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.steps?.toString() ?: "") }
    var workoutStatus by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.workoutDone ?: "") }
    var cardioNote by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.cardioDoneSummary ?: "") }
    var energy by remember(selectedDate, existingLog) { mutableIntStateOf(existingLog?.energyScore ?: 7) }
    var soreness by remember(selectedDate, existingLog) { mutableIntStateOf(existingLog?.sorenessScore ?: 8) }
    var elbow by remember(selectedDate, existingLog) { mutableIntStateOf(existingLog?.elbowScore ?: 9) }
    var triggers by remember(selectedDate, existingLog) {
        mutableStateOf(existingLog?.dailyTriggersCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet())
    }
    var notes by remember(selectedDate, existingLog) { mutableStateOf(existingLog?.freeNotes ?: "") }

    // Weekly Measurements state
    val measDate = selectedDate.toString()
    val existingMeas = remember(measDate, state.measurements) { state.measurements.firstOrNull { it.date == measDate } }
    var waist by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.waistCm?.toString() ?: "") }
    var armR by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.upperArmRightCm?.toString() ?: "") }
    var armL by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.upperArmLeftCm?.toString() ?: "") }
    var foreR by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.forearmRightCm?.toString() ?: "") }
    var foreL by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.forearmLeftCm?.toString() ?: "") }
    var chest by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.chestCm?.toString() ?: "") }
    var thighR by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.thighRightCm?.toString() ?: "") }
    var measNotes by remember(measDate, existingMeas) { mutableStateOf(existingMeas?.notes ?: "") }

    val planDayNum = FormatUtils.planDayNumberForDate(selectedDate, startDate)
    val basePlanTitle = WorkoutPlanSeed.buildDays(state.prefs.day5OhpFirst).first { it.dayNumber == planDayNum }.title
    val planDayTitle = if (selectedDate.isBefore(startDate)) "Pre-Start (Preview D1)" else basePlanTitle

    LazyColumn(
        modifier = modifier.fillMaxSize().background(ForgeTheme.colors.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("BODY RECOMPOSITION", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime, fontWeight = FontWeight.Bold)
            Text("Daily Log", style = MaterialTheme.typography.displayMedium, color = ForgeTheme.colors.textPrimary)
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
                LogTab.entries.forEach { tab ->
                    val sel = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) ForgeTheme.colors.lime else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tab.label, style = MaterialTheme.typography.labelLarge, color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        // Date quick switcher row (Yesterday / Today / Start Date / +/-)
        if (activeTab != LogTab.HISTORY) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ForgeTheme.colors.surface)
                            .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(50))
                            .clickable { selectedDate = selectedDate.minusDays(1) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text("‹", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
                    }
                    listOf(
                        LocalDate.now().minusDays(1) to "Yesterday",
                        LocalDate.now() to "Today",
                        startDate to "Day 1 (${FormatUtils.monthDay(startDate.toString())})",
                    ).distinctBy { it.first }.forEach { (d, lbl) ->
                        val sel = selectedDate == d
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) ForgeTheme.colors.pullCyan else ForgeTheme.colors.surface)
                                .border(1.dp, if (sel) ForgeTheme.colors.pullCyan else ForgeTheme.colors.border, RoundedCornerShape(50))
                                .clickable { selectedDate = d }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary)
                        }
                    }
                    if (selectedDate.isBefore(LocalDate.now())) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ForgeTheme.colors.surface)
                                .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(50))
                                .clickable { selectedDate = selectedDate.plusDays(1) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text("›", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
                        }
                    }
                }
            }
        }

        when (activeTab) {
            LogTab.DAILY -> {
                // Morning Card (2 min)
                item {
                    ForgeCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                ForgePillBadge("MORNING · 2 MIN", ForgeTheme.colors.pullCyan)
                                Spacer(Modifier.height(4.dp))
                                Text(FormatUtils.shortDate(selectedDate.toString()) + " · " + planDayTitle, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                            }
                            state.rollingWeightMap[selectedDate]?.let { avg ->
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("7-DAY AVG", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                                    Text("${String.format(java.util.Locale.ENGLISH, "%.1f", avg)} kg", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.pullCyan)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField("Weight (kg)", weightStr, { weightStr = it }, Modifier.weight(1f))
                            NumericField("Sleep (hrs)", sleepStr, { sleepStr = it }, Modifier.weight(1f))
                        }
                    }
                }

                // Evening Card (3 min)
                item {
                    ForgeCard {
                        ForgePillBadge("EVENING · 3 MIN", ForgeTheme.colors.lime)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumericField("Calories", kcalStr, { kcalStr = it }, Modifier.weight(1f))
                            NumericField("Protein (g)", protStr, { protStr = it }, Modifier.weight(1f))
                            NumericField("Steps", stepsStr, { stepsStr = it }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Workout Status (exact Google Sheet values)", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Y", "Partial", "Rest", "Missed").forEach { status ->
                                val sel = workoutStatus == status
                                val col = when (status) {
                                    "Y" -> ForgeTheme.colors.success
                                    "Partial" -> ForgeTheme.colors.gold
                                    "Rest" -> ForgeTheme.colors.restTeal
                                    else -> ForgeTheme.colors.danger
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) col else ForgeTheme.colors.surfaceElevated)
                                        .border(1.dp, if (sel) col else ForgeTheme.colors.border, RoundedCornerShape(10.dp))
                                        .clickable { workoutStatus = if (sel) "" else status }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(status, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.Black else ForgeTheme.colors.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = cardioNote,
                            onValueChange = { cardioNote = it },
                            label = { Text("Cardio Done (min & HR/RPE)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }

                // Readiness Scores & Triggers
                item {
                    ForgeCard {
                        Text("Energy / Freshness / Elbow Check", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        LabeledSlider("Energy", energy, ForgeTheme.colors.lime) { energy = it }
                        LabeledSlider("Soreness (10 = fresh)", soreness, ForgeTheme.colors.pullCyan) { soreness = it }
                        LabeledSlider("Elbow Tendon (10 = pain-free)", elbow, if (elbow <= 5) ForgeTheme.colors.danger else ForgeTheme.colors.success) { elbow = it }
                        Spacer(Modifier.height(10.dp))
                        Text("Daily Triggers / Context", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WorkoutPlanSeed.DAILY_TRIGGER_CHIPS.forEach { chip ->
                                val sel = chip in triggers
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (sel) ForgeTheme.colors.pushOrange.copy(alpha = 0.22f) else ForgeTheme.colors.surfaceElevated)
                                        .border(1.dp, if (sel) ForgeTheme.colors.pushOrange else ForgeTheme.colors.border, RoundedCornerShape(50))
                                        .clickable {
                                            triggers = if (sel) triggers - chip else triggers + chip
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(chip, fontSize = 11.sp, color = if (sel) ForgeTheme.colors.pushOrange else ForgeTheme.colors.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes (arm pump, exams, food, tweaks...)") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onSaveDailyLog(
                                    DailyLogEntity(
                                        date = selectedDate.toString(),
                                        planDayLabel = planDayTitle,
                                        morningWeightKg = weightStr.toFloatOrNull(),
                                        sleepHrs = sleepStr.toFloatOrNull(),
                                        caloriesKcal = kcalStr.toIntOrNull(),
                                        proteinG = protStr.toIntOrNull(),
                                        steps = stepsStr.toIntOrNull(),
                                        workoutDone = workoutStatus,
                                        cardioDoneSummary = cardioNote,
                                        keyLiftsNotes = existingLog?.keyLiftsNotes ?: "",
                                        energyScore = energy,
                                        sorenessScore = soreness,
                                        elbowScore = elbow,
                                        photoCheckIn = existingLog?.photoCheckIn ?: "",
                                        dailyTriggersCsv = triggers.joinToString(","),
                                        freeNotes = notes,
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.lime, contentColor = ForgeTheme.colors.onLime),
                        ) {
                            Text("SAVE DAILY LOG", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }
            }

            LogTab.MEASURES -> {
                item {
                    val baseline = state.measurements.firstOrNull()
                    ForgeCard {
                        ForgePillBadge("WEEKLY · WED MORNING FASTED", ForgeTheme.colors.restTeal)
                        Spacer(Modifier.height(6.dp))
                        Text("Cold, unpumped tape measurements (cm)", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField("Waist @ Navel", waist, { waist = it }, Modifier.weight(1f))
                            NumericField("Chest", chest, { chest = it }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField("Upper Arm R", armR, { armR = it }, Modifier.weight(1f))
                            NumericField("Upper Arm L", armL, { armL = it }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField("Forearm R", foreR, { foreR = it }, Modifier.weight(1f))
                            NumericField("Forearm L", foreL, { foreL = it }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumericField("Thigh R", thighR, { thighR = it }, Modifier.weight(1f))
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = measNotes,
                            onValueChange = { measNotes = it },
                            label = { Text("Notes (sodium/pump/tape consistency)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        val weekNum = FormatUtils.planWeekNumberForDate(selectedDate, startDate)
                        val milestone = if (state.measurements.isEmpty() || selectedDate == startDate) "Baseline / Day 1" else "Week $weekNum"
                        val anyMeasureEntered = listOf(waist, armR, armL, foreR, foreL, chest, thighR).any { it.toFloatOrNull() != null }
                        Button(
                            onClick = {
                                onSaveMeasurement(
                                    MeasurementEntity(
                                        date = measDate,
                                        milestone = milestone,
                                        waistCm = waist.toFloatOrNull(),
                                        upperArmRightCm = armR.toFloatOrNull(),
                                        upperArmLeftCm = armL.toFloatOrNull(),
                                        forearmRightCm = foreR.toFloatOrNull(),
                                        forearmLeftCm = foreL.toFloatOrNull(),
                                        chestCm = chest.toFloatOrNull(),
                                        thighRightCm = thighR.toFloatOrNull(),
                                        notes = measNotes,
                                    )
                                )
                            },
                            enabled = anyMeasureEntered,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.restTeal, contentColor = Color.Black),
                        ) { Text(if (anyMeasureEntered) "SAVE MEASUREMENTS" else "ENTER AT LEAST 1 MEASUREMENT", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }

                        if (baseline != null && state.measurements.size >= 2) {
                            val latest = state.measurements.last()
                            Spacer(Modifier.height(14.dp))
                            Text("NET CHANGE (Latest vs Baseline)", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                DeltaChip("Waist", if (latest.waistCm != null && baseline.waistCm != null) latest.waistCm - baseline.waistCm else null)
                                DeltaChip("Arm R", if (latest.upperArmRightCm != null && baseline.upperArmRightCm != null) latest.upperArmRightCm - baseline.upperArmRightCm else null)
                                DeltaChip("Forearm R", if (latest.forearmRightCm != null && baseline.forearmRightCm != null) latest.forearmRightCm - baseline.forearmRightCm else null)
                            }
                        }
                    }
                }
                items(state.measurements.reversed(), key = { it.date }) { m ->
                    ForgeCard(contentPadding = 12.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${m.date} · ${m.milestone}", style = MaterialTheme.typography.labelLarge, color = ForgeTheme.colors.textPrimary)
                            Text("Waist ${m.waistCm ?: "—"}cm", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = ForgeTheme.colors.lime)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Arms: ${m.upperArmRightCm ?: "—"}/${m.upperArmLeftCm ?: "—"} · Forearms: ${m.forearmRightCm ?: "—"}/${m.forearmLeftCm ?: "—"} · Chest: ${m.chestCm ?: "—"} · Thigh: ${m.thighRightCm ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForgeTheme.colors.textSecondary,
                        )
                    }
                }
            }

            LogTab.HISTORY -> {
                val dates = List(28) { startDate.plusDays(it.toLong()) }
                val logsByDate = state.dailyLogs.associateBy { it.date }
                items(dates, key = { it.toString() }) { d ->
                    val key = d.toString()
                    val row = logsByDate[key]
                    val dayNum = FormatUtils.planDayNumberForDate(d, startDate)
                    val photoDue = FormatUtils.isPhotoDueDate(d, startDate)
                    ForgeCard(
                        onClick = {
                            selectedDate = d
                            activeTab = LogTab.DAILY
                        },
                        contentPadding = 12.dp,
                        borderColor = if (d == LocalDate.now()) ForgeTheme.colors.lime else ForgeTheme.colors.border,
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${FormatUtils.shortDate(key)} · D$dayNum", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                                    if (photoDue) ForgePillBadge("📸 6 POSES", ForgeTheme.colors.legsViolet)
                                }
                                Text(
                                    "Wt: ${row?.morningWeightKg?.let { "${FormatUtils.formatWeight(it)}kg" } ?: "—"} · Prot: ${row?.proteinG ?: "—"}g · Sleep: ${row?.sleepHrs ?: "—"}h · Steps: ${row?.steps ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForgeTheme.colors.textSecondary,
                                )
                            }
                            if (!row?.workoutDone.isNullOrBlank()) {
                                val c = when (row?.workoutDone) {
                                    "Y" -> ForgeTheme.colors.success
                                    "Partial" -> ForgeTheme.colors.gold
                                    "Rest" -> ForgeTheme.colors.restTeal
                                    else -> ForgeTheme.colors.danger
                                }
                                ForgePillBadge(row!!.workoutDone, c)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d*$"))) onChange(it) },
        label = { Text(label, fontSize = 11.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
    )
}

@Composable
private fun LabeledSlider(label: String, value: Int, color: Color, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
            Text("$value/10", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(1, 10)) },
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
        )
    }
}

@Composable
private fun DeltaChip(label: String, delta: Float?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
        Text(
            FormatUtils.formatSigned(delta, " cm"),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = ForgeTheme.colors.lime,
        )
    }
}
