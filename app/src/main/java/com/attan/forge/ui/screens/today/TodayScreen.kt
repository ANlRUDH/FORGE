package com.attan.forge.ui.screens.today

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.theme.splitAccentColor
import com.attan.forge.core.util.CoachQuotes
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.core.util.MusicPlaybackStatus
import com.attan.forge.core.util.MusicState
import com.attan.forge.core.util.WorldRadioUiState
import com.attan.forge.data.model.AnimType
import com.attan.forge.data.model.ExerciseGuide
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.ui.components.ExerciseAnimationStage
import com.attan.forge.ui.components.ExerciseDetailSheet
import com.attan.forge.ui.components.ForgeCard
import com.attan.forge.ui.components.ForgePillBadge
import com.attan.forge.ui.components.MiniWavingFlag
import com.attan.forge.ui.components.ProgressRing
import com.attan.forge.ui.components.XpLevelBar
import com.attan.forge.ui.viewmodel.MainUiState
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun TodayScreen(
    state: MainUiState,
    musicState: MusicState,
    worldRadioState: WorldRadioUiState,
    selectedDayOverride: Int?,
    onSelectDay: (Int) -> Unit,
    onStartWorkout: (Int) -> Unit,
    onOpenLogTab: () -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleWorldRadio: () -> Unit,
    onRateWorldRadio: (Int) -> Unit,
    onApplyWeightUpgrade: (exerciseId: String, newWeightKg: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val startDate = remember(state.prefs.planStartDate) { FormatUtils.parseDate(state.prefs.planStartDate) }
    val isBeforeStart = today.isBefore(startDate)
    val daysUntilStart = ChronoUnit.DAYS.between(today, startDate).toInt()
    val scheduledDayNumber = FormatUtils.planDayNumberForDate(today, startDate)
    val activeDayNumber = selectedDayOverride ?: scheduledDayNumber
    val currentWeek = FormatUtils.planWeekNumberForDate(today, startDate)
    val cardioWeek = WorkoutPlanSeed.cardioForWeek(currentWeek)
    val allDays = remember(state.prefs.day5OhpFirst) { WorkoutPlanSeed.buildDays(state.prefs.day5OhpFirst) }
    val dayTemplate = allDays.first { it.dayNumber == activeDayNumber }
    val accent = splitAccentColor(dayTemplate.splitKey, ForgeTheme.colors)
    val todayLog = state.dailyLogs.firstOrNull { it.date == today.toString() }
    val photoDue = FormatUtils.isPhotoDueDate(today, startDate) || isBeforeStart
    val measureDue = FormatUtils.isMeasurementDueDate(today, startDate) || isBeforeStart

    var previewGuide by remember { mutableStateOf<ExerciseGuide?>(null) }

    val starAnimType = remember(dayTemplate) {
        when (dayTemplate.dayNumber) {
            1 -> AnimType.DEADLIFT
            2 -> AnimType.FLAT_BENCH_PRESS
            3 -> AnimType.LEG_PRESS
            4 -> AnimType.BICEP_CURL
            5 -> AnimType.OVERHEAD_TRICEP_EXT
            6 -> AnimType.ROMANIAN_DEADLIFT
            else -> AnimType.STRETCH_BACK
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(ForgeTheme.colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // === Top Header: Brand + Streak + Shields ===
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (isBeforeStart) "STARTS IN $daysUntilStart DAY${if (daysUntilStart == 1) "" else "S"}" else "WEEK $currentWeek · ${FormatUtils.shortDate(today.toString()).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForgeTheme.colors.lime,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "FORGE",
                        style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 1.4.sp),
                        color = ForgeTheme.colors.textPrimary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Streak Flame Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ForgeTheme.colors.surface)
                            .border(1.dp, ForgeTheme.colors.gold.copy(alpha = 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = ForgeTheme.colors.gold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${state.currentStreakDays}d", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
                    }
                    // Comeback Shield Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ForgeTheme.colors.surface)
                            .border(1.dp, ForgeTheme.colors.pullCyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = ForgeTheme.colors.pullCyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${state.prefs.comebackShields}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
                    }
                    // Clean Settings Gear (replaces AI Hub tab!)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ForgeTheme.colors.surface)
                            .border(1.dp, ForgeTheme.colors.border, CircleShape)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Settings, "Settings", tint = ForgeTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // === XP Level Strip ===
        item {
            ForgeCard(contentPadding = 9.dp, cornerRadius = 16.dp) {
                XpLevelBar(
                    level = state.rank.level,
                    rankTitle = state.rank.title,
                    xp = state.totalXp,
                    progress = state.rank.progressFraction,
                )
            }
        }

        // === Daily World Radio Roulette (1 country/day, NO skip — only Play/Stop + Rating!) ===
        item {
            val ws = worldRadioState.todayStation
            val isThisPlaying = musicState.isWorldRadio &&
                (musicState.status == MusicPlaybackStatus.PLAYING || musicState.status == MusicPlaybackStatus.BUFFERING)
            val isBuffering = musicState.isWorldRadio && musicState.status == MusicPlaybackStatus.BUFFERING
            val c1 = Color(ws.flagColor1)
            val c2 = Color(ws.flagColor2)
            val c3 = Color(ws.flagColor3)
            val statusBorder = when {
                isThisPlaying -> ForgeTheme.colors.lime.copy(alpha = 0.65f)
                worldRadioState.isFromMissedQueue -> ForgeTheme.colors.gold.copy(alpha = 0.55f)
                else -> ForgeTheme.colors.border
            }

            ForgeCard(
                borderColor = statusBorder,
                contentPadding = 9.dp,
                cornerRadius = 16.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniWavingFlag(
                        color1 = c1,
                        color2 = c2,
                        color3 = c3,
                        modifier = Modifier
                            .size(width = 40.dp, height = 27.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = when {
                                    isBuffering -> "TUNING IN…"
                                    isThisPlaying -> "ON AIR · ${worldRadioState.countriesExploredCount}/${worldRadioState.totalCountries}"
                                    worldRadioState.isFromMissedQueue -> "RETRY FROM QUEUE"
                                    else -> "TODAY'S COUNTRY · ${worldRadioState.countriesExploredCount}/${worldRadioState.totalCountries}"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isThisPlaying) ForgeTheme.colors.lime else if (worldRadioState.isFromMissedQueue) ForgeTheme.colors.gold else ForgeTheme.colors.textMuted,
                            )
                            if (worldRadioState.missedQueueCount > 0 && !worldRadioState.isFromMissedQueue) {
                                Text(
                                    "(${worldRadioState.missedQueueCount} queued)",
                                    fontSize = 9.sp,
                                    color = ForgeTheme.colors.gold,
                                )
                            }
                        }
                        Text(
                            text = "${ws.flagEmoji} ${ws.country}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ForgeTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                isThisPlaying && musicState.nowPlaying.isNotBlank() -> musicState.nowPlaying
                                !worldRadioState.failedNotice.isNullOrBlank() -> worldRadioState.failedNotice
                                else -> "${ws.stationName} · ${ws.bitrate}k ${ws.codec}"
                            },
                            fontSize = 10.sp,
                            color = if (!worldRadioState.failedNotice.isNullOrBlank() && !isThisPlaying) ForgeTheme.colors.gold else ForgeTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    // ONLY Play / Stop — strictly no skip button!
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isThisPlaying) ForgeTheme.colors.surfaceElevated else ForgeTheme.colors.lime)
                            .border(1.dp, if (isThisPlaying) ForgeTheme.colors.lime else ForgeTheme.colors.lime, CircleShape)
                            .clickable(onClick = onToggleWorldRadio),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isBuffering -> CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ForgeTheme.colors.lime,
                                strokeWidth = 2.dp,
                            )
                            isThisPlaying -> Icon(
                                Icons.Rounded.Stop,
                                contentDescription = "Stop World Radio",
                                tint = ForgeTheme.colors.lime,
                                modifier = Modifier.size(20.dp),
                            )
                            else -> Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Play Today's Country Radio",
                                tint = ForgeTheme.colors.onLime,
                                modifier = Modifier.size(23.dp),
                            )
                        }
                    }
                }

                // Rating question appears once today's station has been played!
                if (worldRadioState.playedToday) {
                    Spacer(Modifier.height(5.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ForgeTheme.colors.background.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (worldRadioState.todayRating != null) "Rated ${worldRadioState.todayRating}/5 ★" else "Rate ${ws.country}:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (worldRadioState.todayRating != null) ForgeTheme.colors.gold else ForgeTheme.colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            (1..5).forEach { star ->
                                val filled = (worldRadioState.todayRating ?: 0) >= star
                                Icon(
                                    imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Rate $star stars",
                                    tint = if (filled) ForgeTheme.colors.gold else ForgeTheme.colors.textMuted,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .clip(CircleShape)
                                        .clickable { onRateWorldRadio(star) }
                                        .padding(1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // === 7-Day Split Selector Strip (Wed -> Tue matching Google Sheet!) ===
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                    val weekStart = today.minusDays((scheduledDayNumber - 1).toLong()).toString()
                    allDays.forEach { d ->
                    val isSel = d.dayNumber == activeDayNumber
                    val isTodayPlan = d.dayNumber == scheduledDayNumber
                    val doneThisWeek = state.sessions.any { it.planDayNumber == d.dayNumber && it.status == "Completed" && it.date >= startDate.toString() && it.date >= weekStart }
                    val dAccent = splitAccentColor(d.splitKey, ForgeTheme.colors)
                    val bg by animateColorAsState(
                        if (isSel) dAccent else ForgeTheme.colors.surface, label = "day_chip_bg"
                    )
                        Column(
                            modifier = Modifier
                                .width(60.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(bg)
                                .border(
                                    width = if (isTodayPlan && !isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) dAccent else if (isTodayPlan) dAccent.copy(alpha = 0.7f) else ForgeTheme.colors.border,
                                    shape = RoundedCornerShape(15.dp),
                                )
                                .clickable { onSelectDay(d.dayNumber) }
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                        Text(
                            d.weekdayDefault.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) ForgeTheme.colors.onLime else ForgeTheme.colors.textMuted,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            if (doneThisWeek) "✓ D${d.dayNumber}" else "D${d.dayNumber}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (doneThisWeek) 13.sp else 14.sp,
                            color = if (isSel) ForgeTheme.colors.onLime else if (doneThisWeek) ForgeTheme.colors.success else ForgeTheme.colors.textPrimary,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            d.shortTitle.replace(" ★", ""),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSel) ForgeTheme.colors.onLime.copy(alpha = 0.85f) else dAccent,
                        )
                    }
                }
            }
        }

        // === HERO WORKOUT CARD with LIVE Animated Preview! ===
        item {
            val isResuming = state.activeSession != null && state.activeSession.status == "InProgress"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.16f), ForgeTheme.colors.surface)
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(12.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ForgePillBadge(
                                text = if (isResuming) "IN PROGRESS" else if (isBeforeStart && activeDayNumber == 1) "TOMORROW · START" else dayTemplate.splitKey,
                                accent = if (isResuming) ForgeTheme.colors.lime else accent,
                            )
                            if (dayTemplate.isArmPriority) {
                                ForgePillBadge("ARM PRIORITY", ForgeTheme.colors.gold)
                            }
                        }
                        if (!dayTemplate.isRestDay) {
                            Text(
                                "~${dayTemplate.exercises.sumOf { it.estimatedMinutes } + 38} min",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = ForgeTheme.colors.textSecondary,
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        dayTemplate.title,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 25.sp),
                        color = ForgeTheme.colors.textPrimary,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        dayTemplate.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ForgeTheme.colors.textSecondary,
                    )

                    Spacer(Modifier.height(7.dp))
                    ExerciseAnimationStage(
                        animType = starAnimType,
                        accentColor = accent,
                        height = 96.dp,
                        showControls = false,
                        compactMode = true,
                    )

                    if (!dayTemplate.isRestDay) {
                        Spacer(Modifier.height(7.dp))
                        // Sneak-peek first 3 exercises pills (tap any to open animation guide!)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            dayTemplate.exercises.filter { !it.isWarmupSet }.take(4).forEach { slot ->
                                val g = WorkoutPlanSeed.EXERCISE_GUIDES[slot.exerciseId]
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ForgeTheme.colors.surfaceElevated)
                                        .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(10.dp))
                                        .clickable { previewGuide = g }
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        "${slot.orderLabel}. ${g?.shortName ?: slot.displayTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ForgeTheme.colors.textPrimary,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(9.dp))
                        Button(
                            onClick = { onStartWorkout(dayTemplate.dayNumber) },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForgeTheme.colors.lime,
                                contentColor = ForgeTheme.colors.onLime,
                            ),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isResuming -> "RESUME ${state.activeSession?.planDayTitle?.uppercase()}"
                                    isBeforeStart -> "PREVIEW & START DAY ${dayTemplate.dayNumber}"
                                    else -> "START DAY ${dayTemplate.dayNumber} WORKOUT"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    } else {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            dayTemplate.dayNote ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForgeTheme.colors.restTeal,
                        )
                    }
                }
            }
        }

        // === Coach One-Liner (Playful & Context-Aware) ===
        item {
            ForgeCard(
                containerColor = ForgeTheme.colors.surfaceElevated,
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text("💬", fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        CoachQuotes.forDay(activeDayNumber, isBeforeStart, state.latestElbowScore),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ForgeTheme.colors.textPrimary,
                    )
                }
            }
        }

        // === Progression Alerts ("LEVEL UP READY!") ===
        if (state.progressionAlerts.isNotEmpty()) {
            item {
                val alert = state.progressionAlerts.first()
                ForgeCard(
                    containerColor = ForgeTheme.colors.gold.copy(alpha = 0.12f),
                    borderColor = ForgeTheme.colors.gold.copy(alpha = 0.45f),
                    contentPadding = 14.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.TrendingUp, null, tint = ForgeTheme.colors.gold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("LEVEL UP READY · ${alert.exerciseName}", style = MaterialTheme.typography.labelLarge, color = ForgeTheme.colors.gold)
                            Text(
                                "${FormatUtils.formatWeightKg(alert.currentWeightKg)} → ${FormatUtils.formatWeightKg(alert.suggestedWeightKg)} (${alert.reason})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ForgeTheme.colors.textPrimary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ForgeTheme.colors.gold)
                                .clickable { onApplyWeightUpgrade(alert.exerciseId, alert.suggestedWeightKg) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("APPLY", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                    }
                }
            }
        }

        // === Elbow Caution Alert if score <= 5 ===
        if (state.latestElbowScore != null && state.latestElbowScore <= 5) {
            item {
                ForgeCard(
                    containerColor = ForgeTheme.colors.danger.copy(alpha = 0.12f),
                    borderColor = ForgeTheme.colors.danger.copy(alpha = 0.4f),
                    contentPadding = 13.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = ForgeTheme.colors.danger, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Tendon Caution Mode (${state.latestElbowScore}/10 elbow): keep 2–3 RIR on wrist curls, pronation & reverse EZ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForgeTheme.colors.textPrimary,
                        )
                    }
                }
            }
        }

        // === Daily Check-In Progress Rings (Morning + Evening + Cardio Phase) ===
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val morningDone = (if (todayLog?.morningWeightKg != null) 0.5f else 0f) + (if (todayLog?.sleepHrs != null) 0.5f else 0f)
                val eveningDone = (if (todayLog?.caloriesKcal != null) 0.34f else 0f) +
                    (if (todayLog?.proteinG != null) 0.33f else 0f) +
                    (if (todayLog?.steps != null) 0.33f else 0f)

                ForgeCard(modifier = Modifier.weight(1f), onClick = onOpenLogTab, contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = morningDone,
                            color = ForgeTheme.colors.pullCyan,
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Text(
                                "${(morningDone * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForgeTheme.colors.textPrimary,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Morning", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                            Text("Weight · Sleep", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                        }
                    }
                }

                ForgeCard(modifier = Modifier.weight(1f), onClick = onOpenLogTab, contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = eveningDone,
                            color = ForgeTheme.colors.lime,
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Text(
                                "${(eveningDone * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForgeTheme.colors.textPrimary,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Evening", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                            Text("Macros · Steps", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                        }
                    }
                }
            }
        }

        // === Smart Check-In Reminders (Unified highlighted checklist — no duplicates!) ===
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val photosToday = state.photos.count { it.date == today.toString() }
                val measToday = state.measurements.any { it.date == today.toString() }
                val unfilledItems = buildList {
                    if (photoDue && photosToday == 0) {
                        add(Triple(if (isBeforeStart) "Baseline Day 0 Photos (6 Poses)" else "Photo Check-In Due (6 Poses)", "Zero flexing excuses — tap to launch Pose Guide!", onOpenPhotos))
                    }
                    if (!isBeforeStart && (todayLog?.morningWeightKg == null || todayLog.sleepHrs == null)) {
                        add(Triple("Morning Weight & Sleep", "Step on the scale before it writes a sad poem.", onOpenLogTab))
                    }
                    if (measureDue && !measToday) {
                        add(Triple(if (isBeforeStart) "Baseline Measurements (Wed)" else "Weekly Measurements (Wed)", "Cold & unpumped: waist, arms R/L, forearms R/L.", onOpenLogTab))
                    }
                    if (!isBeforeStart && (todayLog?.caloriesKcal == null || todayLog.proteinG == null || todayLog.steps == null)) {
                        add(Triple("Evening Macros & Steps", "Protein check — chicken breasts are judging you.", onOpenLogTab))
                    }
                }
                if (unfilledItems.isNotEmpty()) {
                    ForgeCard(
                        containerColor = ForgeTheme.colors.gold.copy(alpha = 0.10f),
                        borderColor = ForgeTheme.colors.gold.copy(alpha = 0.55f),
                        contentPadding = 13.dp,
                    ) {
                        ForgePillBadge("NEEDS YOUR TAP TODAY · ${unfilledItems.size}", ForgeTheme.colors.gold)
                        Spacer(Modifier.height(8.dp))
                        unfilledItems.forEachIndexed { idx, (title, joke, action) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ForgeTheme.colors.background.copy(alpha = 0.65f))
                                    .clickable { action() }
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(ForgeTheme.colors.gold))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary, fontSize = 13.sp)
                                    Text(joke, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = ForgeTheme.colors.gold, modifier = Modifier.size(18.dp))
                            }
                            if (idx < unfilledItems.lastIndex) Spacer(Modifier.height(6.dp))
                        }
                    }
                } else {
                    ForgeCard(
                        containerColor = ForgeTheme.colors.success.copy(alpha = 0.09f),
                        borderColor = ForgeTheme.colors.success.copy(alpha = 0.4f),
                        contentPadding = 12.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = ForgeTheme.colors.success, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "All check-ins locked in today. Go lift heavy or recover.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ForgeTheme.colors.textPrimary,
                            )
                        }
                    }
                }

                // Cardio phase card
                ForgeCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CARDIO · ${cardioWeek.weekRangeLabel.uppercase()}", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.pullCyan, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(cardioWeek.jogDayTitle, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                            Text(cardioWeek.weeklyTotalLabel + "/wk target", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                        }
                        ForgePillBadge("WEEK $currentWeek", ForgeTheme.colors.pullCyan)
                    }
                }
            }
        }
    }

    previewGuide?.let { guide ->
        ExerciseDetailSheet(
            guide = guide,
            recentSets = state.allSets.filter { it.exerciseId == guide.id && it.completed && !it.isWarmup },
            elbowScore = state.latestElbowScore,
            onDismiss = { previewGuide = null },
        )
    }
}
