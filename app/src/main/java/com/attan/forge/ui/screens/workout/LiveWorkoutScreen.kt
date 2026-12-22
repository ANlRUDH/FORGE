package com.attan.forge.ui.screens.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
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
import com.attan.forge.core.util.CoachQuotes
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.core.util.GymVibeTrack
import com.attan.forge.core.util.MusicPlaybackStatus
import com.attan.forge.core.util.MusicState
import com.attan.forge.core.util.WorldRadioUiState
import com.attan.forge.data.db.SetLogEntity
import com.attan.forge.data.model.CardioWeekPlan
import com.attan.forge.data.model.ExerciseGuide
import com.attan.forge.data.model.PlannedExerciseSlot
import com.attan.forge.data.repository.ForgeRepository
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.ui.components.ExerciseAnimationStage
import com.attan.forge.ui.components.ExerciseDetailSheet
import com.attan.forge.ui.components.ForgeCard
import com.attan.forge.ui.components.ForgePillBadge
import com.attan.forge.ui.components.OdometerText
import com.attan.forge.ui.components.PlateCalculatorSheet
import com.attan.forge.ui.components.ProgressRing
import com.attan.forge.ui.components.TreadmillCardioPlayer
import com.attan.forge.ui.viewmodel.MainUiState
import com.attan.forge.ui.viewmodel.RestTimerState

private enum class WorkoutPhase(val label: String) {
    WARMUP("Warmup"),
    LIFTS("Lifts"),
    CARDIO("Cardio"),
    COOLDOWN("Cooldown"),
}

@Composable
fun LiveWorkoutScreen(
    state: MainUiState,
    elapsedSec: Int,
    restTimer: RestTimerState,
    cardioWeek: CardioWeekPlan,
    musicState: MusicState,
    worldRadioState: WorldRadioUiState,
    finishSummary: ForgeRepository.FinishSummary?,
    onBack: () -> Unit,
    onCycleVibeTrack: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onStopMusic: () -> Unit,
    onRateWorldRadio: (Int) -> Unit,
    onToggleWarmup: (sessionId: Long, itemId: String, total: Int) -> Unit,
    onToggleCooldown: (sessionId: Long, itemId: String, total: Int) -> Unit,
    onUpdateSet: (SetLogEntity, Int?) -> Unit,
    onAddExtraSet: (Long, SetLogEntity) -> Unit,
    onSelectVariation: (Long, String, String, String) -> Unit,
    onCardio1Done: (Long, String, Int, String) -> Unit,
    onToggleCardio2: (Long, Boolean) -> Unit,
    onCardioPhaseSwitch: () -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onFinishWorkout: (energy: Int?, soreness: Int?, elbow: Int?, notes: String) -> Unit,
    onDiscardWorkout: () -> Unit,
    onDismissSummary: () -> Unit,
) {
    val session = state.activeSession
    // Keep screen awake during an active gym workout so rest timers & animations never dim mid-set!
    val hostView = LocalView.current
    DisposableEffect(hostView, session != null) {
        val prev = hostView.keepScreenOn
        if (session != null) hostView.keepScreenOn = true
        onDispose { hostView.keepScreenOn = prev }
    }
    if (session == null && finishSummary == null) {
        // Show sleek loading shell while Room emits the newly started session (prevents frame-1 bounce!)
        Box(
            modifier = Modifier.fillMaxSize().background(ForgeTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            Text("Preparing your session…", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textSecondary)
        }
        return
    }

    var activePhase by remember { mutableStateOf(WorkoutPhase.LIFTS) }
    var expandedSlotKey by remember { mutableStateOf<String?>(null) }
    var detailGuide by remember { mutableStateOf<Pair<ExerciseGuide, PlannedExerciseSlot>?>(null) }
    var plateCalcTarget by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val template = remember(session?.planDayNumber, state.prefs.day5OhpFirst) {
        WorkoutPlanSeed.buildDays(state.prefs.day5OhpFirst)
            .firstOrNull { it.dayNumber == (session?.planDayNumber ?: 1) }
            ?: WorkoutPlanSeed.buildDays(false).first()
    }
    val accent = splitAccentColor(template.splitKey, ForgeTheme.colors)
    val sessionSets = remember(state.allSets, session?.id) {
        state.allSets.filter { it.sessionId == session?.id }.sortedBy { it.id }
    }
    val doneWorkingSets = sessionSets.count { it.completed && !it.isWarmup }
    val totalWorkingSets = sessionSets.count { !it.isWarmup }.coerceAtLeast(1)
    val warmupChecked = session?.warmupCheckedKeys?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    val cooldownChecked = session?.cooldownCheckedKeys?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    val near90Min = elapsedSec >= 80 * 60

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ForgeTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (session != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                // === Sticky Top Bar ===
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ForgeTheme.colors.surface)
                            .border(1.dp, ForgeTheme.colors.border, CircleShape)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, "Minimize", tint = ForgeTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(template.title, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, null, tint = if (near90Min) ForgeTheme.colors.gold else accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${FormatUtils.formatElapsed(elapsedSec)}  ·  $doneWorkingSets/$totalWorkingSets sets",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = if (near90Min) ForgeTheme.colors.gold else ForgeTheme.colors.textSecondary,
                            )
                        }
                    }
                    // Live Radio Pill (shows World Radio country when active, or cycles the 8 gym radios)
                    val vibeTrack = musicState.track
                    val isRadioOn = musicState.isWorldRadio || vibeTrack != GymVibeTrack.OFF
                    val radioDotColor = when (musicState.status) {
                        MusicPlaybackStatus.PLAYING -> ForgeTheme.colors.success
                        MusicPlaybackStatus.BUFFERING -> ForgeTheme.colors.gold
                        MusicPlaybackStatus.ERROR -> ForgeTheme.colors.danger
                        else -> accent
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (!isRadioOn) ForgeTheme.colors.surface else accent.copy(alpha = 0.2f))
                            .border(1.dp, if (!isRadioOn) ForgeTheme.colors.border else accent, RoundedCornerShape(50))
                            .clickable(onClick = onCycleVibeTrack)
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isRadioOn) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(radioDotColor))
                            Spacer(Modifier.width(4.dp))
                        } else {
                            Icon(Icons.Rounded.MusicNote, "Music", tint = ForgeTheme.colors.textMuted, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                        }
                        val pillLabel = if (musicState.isWorldRadio && musicState.worldStation != null) {
                            musicState.worldStation.flagEmoji
                        } else {
                            vibeTrack.shortLabel
                        }
                        Text(pillLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { showFinishDialog = true },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForgeTheme.colors.lime,
                            contentColor = ForgeTheme.colors.onLime,
                        ),
                    ) {
                        Text("FINISH", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }

                // === Phase Stepper Tabs ===
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ForgeTheme.colors.surface)
                        .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WorkoutPhase.entries.forEach { phase ->
                        val sel = activePhase == phase
                        val done = when (phase) {
                            WorkoutPhase.WARMUP -> session.warmupCompleted
                            WorkoutPhase.LIFTS -> doneWorkingSets >= totalWorkingSets
                            WorkoutPhase.CARDIO -> session.cardio1Completed
                            WorkoutPhase.COOLDOWN -> session.cooldownCompleted
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent else Color.Transparent)
                                .clickable { activePhase = phase }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (if (done && !sel) "✓ " else "") + phase.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) ForgeTheme.colors.onLime else if (done) ForgeTheme.colors.success else ForgeTheme.colors.textSecondary,
                            )
                        }
                    }
                }

                // === Live Radio Now-Playing Strip (strictly NO skip button during World Radio!) ===
                AnimatedVisibility(visible = musicState.isWorldRadio || musicState.track != GymVibeTrack.OFF) {
                    val isBusy = musicState.status == MusicPlaybackStatus.PLAYING || musicState.status == MusicPlaybackStatus.BUFFERING
                    val stripColor = when (musicState.status) {
                        MusicPlaybackStatus.PLAYING -> ForgeTheme.colors.success
                        MusicPlaybackStatus.BUFFERING -> ForgeTheme.colors.gold
                        MusicPlaybackStatus.ERROR -> ForgeTheme.colors.danger
                        else -> ForgeTheme.colors.textMuted
                    }
                    val stripLabel = if (musicState.isWorldRadio && musicState.worldStation != null) {
                        "${musicState.worldStation.flagEmoji} ${musicState.worldStation.country}"
                    } else {
                        musicState.track.label
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(stripColor.copy(alpha = 0.09f))
                            .border(1.dp, stripColor.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(stripColor))
                        Spacer(Modifier.width(7.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (musicState.status) {
                                    MusicPlaybackStatus.PLAYING -> "$stripLabel · ${if (musicState.isWorldRadio) "WORLD" else if (musicState.track.isOfflineFolder) "OFFLINE" else "LIVE"}"
                                    MusicPlaybackStatus.BUFFERING -> "$stripLabel · BUFFERING"
                                    MusicPlaybackStatus.PAUSED -> "$stripLabel · PAUSED"
                                    MusicPlaybackStatus.ERROR -> "$stripLabel · ERROR"
                                    MusicPlaybackStatus.IDLE -> stripLabel
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = JetBrainsMonoFamily,
                                color = stripColor,
                            )
                            Text(
                                text = musicState.errorMessage ?: musicState.nowPlaying.ifBlank { musicState.worldStation?.stationName ?: musicState.track.subtitle },
                                fontSize = 11.sp,
                                color = ForgeTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            if (isBusy) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            "Play/Pause",
                            tint = ForgeTheme.colors.textPrimary,
                            modifier = Modifier.size(26.dp).clip(CircleShape).clickable(onClick = onToggleMusicPlayPause).padding(4.dp),
                        )
                        if (!musicState.isWorldRadio) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                "Next Station",
                                tint = ForgeTheme.colors.textSecondary,
                                modifier = Modifier.size(26.dp).clip(CircleShape).clickable(onClick = onCycleVibeTrack).padding(4.dp),
                            )
                        }
                        Icon(
                            Icons.Rounded.Stop,
                            "Mute Radio",
                            tint = ForgeTheme.colors.textMuted,
                            modifier = Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onStopMusic).padding(4.dp),
                        )
                    }
                }

                // === Phase Body ===
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 14.dp, end = 14.dp, top = 10.dp,
                        bottom = if (restTimer.running) 136.dp else 44.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (near90Min && activePhase == WorkoutPhase.CARDIO) {
                        item {
                            ForgeCard(
                                containerColor = ForgeTheme.colors.gold.copy(alpha = 0.14f),
                                borderColor = ForgeTheme.colors.gold.copy(alpha = 0.45f),
                                contentPadding = 12.dp,
                            ) {
                                Text(
                                    "Session is near 90 min — totally okay to skip optional Cardio 2 finisher today per your plan!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ForgeTheme.colors.textPrimary,
                                )
                            }
                        }
                    }

                    when (activePhase) {
                        WorkoutPhase.WARMUP -> {
                            item {
                                Text("Dynamic Warmup (${template.warmupMinutes})", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                                Text("Tap to animate & check off each movement", style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)
                            }
                            items(template.warmups, key = { it.id }) { item ->
                                val checked = item.id in warmupChecked
                                ForgeCard(
                                    borderColor = if (checked) ForgeTheme.colors.success.copy(alpha = 0.5f) else ForgeTheme.colors.border,
                                    contentPadding = 12.dp,
                                    onClick = { onToggleWarmup(session.id, item.id, template.warmups.size) },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(28.dp).clip(CircleShape)
                                                .background(if (checked) ForgeTheme.colors.success else ForgeTheme.colors.surfaceElevated)
                                                .border(1.dp, if (checked) ForgeTheme.colors.success else ForgeTheme.colors.border, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (checked) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                                            Text("${item.prescription} · ${item.cue}", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    ExerciseAnimationStage(
                                        animType = item.animType,
                                        accentColor = accent,
                                        height = 112.dp,
                                        showControls = false,
                                        compactMode = true,
                                    )
                                }
                            }
                            item {
                                Button(
                                    onClick = { activePhase = WorkoutPhase.LIFTS },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ForgeTheme.colors.onLime),
                                ) { Text("MOVE TO LIFTS →", fontWeight = FontWeight.Bold) }
                            }
                        }

                        WorkoutPhase.LIFTS -> {
                            items(template.exercises, key = { it.slotKey }) { slot ->
                                val guide = WorkoutPlanSeed.EXERCISE_GUIDES[slot.exerciseId] ?: return@items
                                val slotSets = sessionSets.filter { it.slotKey == slot.slotKey }
                                val isExpanded = expandedSlotKey == slot.slotKey ||
                                    (expandedSlotKey == null && slotSets.any { !it.completed } &&
                                        template.exercises.firstOrNull { s -> sessionSets.filter { it.slotKey == s.slotKey }.any { !it.completed } }?.slotKey == slot.slotKey)
                                val allDone = slotSets.isNotEmpty() && slotSets.all { it.completed }

                                ForgeCard(
                                    borderColor = when {
                                        allDone -> ForgeTheme.colors.success.copy(alpha = 0.5f)
                                        isExpanded -> accent.copy(alpha = 0.55f)
                                        else -> ForgeTheme.colors.border
                                    },
                                    contentPadding = 14.dp,
                                ) {
                                    // Header row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedSlotKey = if (isExpanded) "__none__" else slot.slotKey
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(if (allDone) ForgeTheme.colors.success else accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (allDone) {
                                                Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text(slot.orderLabel, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    slot.displayTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = ForgeTheme.colors.textPrimary,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (slot.isArmPriorityMove) {
                                                    ForgePillBadge("★ ARM", ForgeTheme.colors.gold)
                                                }
                                            }
                                            val prevBest = remember(state.allSets, slot.exerciseId, session.date) {
                                                state.allSets
                                                    .filter { it.exerciseId == slot.exerciseId && it.completed && !it.isWarmup && it.date < session.date }
                                                    .maxByOrNull { it.date }
                                            }
                                            Text(
                                                "${slot.sets}×${slot.minReps}–${slot.maxReps}${if (slot.isTimedSeconds) "s" else ""}  ·  Rest ${slot.restLabel}  ·  ${slot.weightDisplayNote}" +
                                                    (prevBest?.let {
                                                        val repPart = if (slot.isTimedSeconds) "${it.durationSec ?: 45}s" else "${it.reps ?: 0}"
                                                        "  ·  Last: ${FormatUtils.formatWeight(it.weightKg ?: 0f)}kg×$repPart"
                                                    } ?: ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ForgeTheme.colors.textSecondary,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(ForgeTheme.colors.surfaceElevated)
                                                .clickable { detailGuide = guide to slot },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, "Guide", tint = accent, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    // Expanded Interactive Animation + Set Logger!
                                    AnimatedVisibility(visible = isExpanded) {
                                        Column {
                                            Spacer(Modifier.height(10.dp))
                                            val chosenVar = slotSets.firstOrNull()?.variation ?: ""
                                            val animType = guide.variations.firstOrNull { it.label == chosenVar }?.animType ?: guide.animType
                                            ExerciseAnimationStage(
                                                animType = animType,
                                                accentColor = accent,
                                                height = 176.dp,
                                                showControls = true,
                                            )

                                            if (guide.isTendonSensitive || !slot.specialNote.isNullOrBlank()) {
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            if (guide.isTendonSensitive) ForgeTheme.colors.danger.copy(alpha = 0.12f)
                                                            else accent.copy(alpha = 0.10f)
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (guide.isTendonSensitive) {
                                                        Icon(Icons.Rounded.WarningAmber, null, tint = ForgeTheme.colors.danger, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                    }
                                                    Text(
                                                        slot.specialNote ?: guide.tendonNote ?: "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ForgeTheme.colors.textPrimary,
                                                    )
                                                }
                                            }

                                            // Utility Chips: Guide, Plates, Variation
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                UtilityChip("How to do it", Icons.AutoMirrored.Rounded.HelpOutline, accent) {
                                                    detailGuide = guide to slot
                                                }
                                                guide.equipment.barWeightKg?.let { bar ->
                                                    UtilityChip("Plate Calc", Icons.Rounded.FitnessCenter, ForgeTheme.colors.lime) {
                                                        val wt = slotSets.firstOrNull()?.weightKg ?: (bar + 20f)
                                                        plateCalcTarget = wt to bar
                                                    }
                                                }
                                                if (guide.variations.isNotEmpty()) {
                                                    val cur = slotSets.firstOrNull()?.variation?.ifBlank { guide.variations.first().label } ?: ""
                                                    UtilityChip("Swap: $cur", Icons.Rounded.SwapHoriz, ForgeTheme.colors.pullCyan) {
                                                        detailGuide = guide to slot
                                                    }
                                                }
                                            }

                                            Spacer(Modifier.height(10.dp))
                                            // Set logger rows!
                                            slotSets.forEach { setRow ->
                                                SetLoggerRow(
                                                    setLog = setRow,
                                                    isTimedSeconds = slot.isTimedSeconds,
                                                    accent = accent,
                                                    onUpdate = { updated ->
                                                        onUpdateSet(updated, if (updated.completed) slot.restSeconds else null)
                                                    },
                                                )
                                                Spacer(Modifier.height(6.dp))
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    slot.progressionRuleText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ForgeTheme.colors.gold,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                slotSets.lastOrNull()?.let { last ->
                                                    TextButton(onClick = { onAddExtraSet(session.id, last) }) {
                                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp), tint = accent)
                                                        Spacer(Modifier.width(2.dp))
                                                        Text("Add Set", fontSize = 11.sp, color = accent)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TextButton(onClick = { showDiscardDialog = true }) {
                                        Text("Discard", color = ForgeTheme.colors.danger)
                                    }
                                    Button(
                                        onClick = { activePhase = WorkoutPhase.CARDIO },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ForgeTheme.colors.onLime),
                                    ) { Text("NEXT: CARDIO →", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }

                        WorkoutPhase.CARDIO -> {
                            item {
                                Text("Cardio 1 — Main Session", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                                Spacer(Modifier.height(4.dp))
                                TreadmillCardioPlayer(
                                    cardioWeek = cardioWeek,
                                    isJogDay = template.cardio1IsJogProgression,
                                    canSwapToIncline = template.cardio1CanSwapToIncline,
                                    alreadyCompleted = session.cardio1Completed,
                                    onPhaseSwitch = onCardioPhaseSwitch,
                                    onComplete = { type, mins, rpe ->
                                        onCardio1Done(session.id, type, mins, rpe)
                                    },
                                )
                            }
                            item {
                                ForgeCard(
                                    borderColor = if (session.cardio2Completed) ForgeTheme.colors.success.copy(alpha = 0.5f) else ForgeTheme.colors.border,
                                    onClick = if (template.cardio2Optional) {
                                        { onToggleCardio2(session.id, !session.cardio2Completed) }
                                    } else null,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            ForgePillBadge(
                                                if (template.cardio2Optional) "OPTIONAL FINISHER" else "SKIP TODAY",
                                                if (template.cardio2Optional) ForgeTheme.colors.pullCyan else ForgeTheme.colors.textMuted,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(template.cardio2Label, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                                            Text(template.cardio2Sublabel, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)
                                        }
                                        if (template.cardio2Optional) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(if (session.cardio2Completed) ForgeTheme.colors.success else ForgeTheme.colors.surfaceElevated)
                                                    .border(1.dp, if (session.cardio2Completed) ForgeTheme.colors.success else ForgeTheme.colors.border, CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (session.cardio2Completed) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                Button(
                                    onClick = { activePhase = WorkoutPhase.COOLDOWN },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ForgeTheme.colors.onLime),
                                ) { Text("NEXT: COOLDOWN →", fontWeight = FontWeight.Bold) }
                            }
                        }

                        WorkoutPhase.COOLDOWN -> {
                            item {
                                Text("Cooldown Stretches (${template.cooldownMinutes})", style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                                Text("Hold each stretch 30 sec with slow deep exhales.", style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)
                            }
                            items(template.cooldowns, key = { it.id }) { item ->
                                val checked = item.id in cooldownChecked
                                ForgeCard(
                                    borderColor = if (checked) ForgeTheme.colors.success.copy(alpha = 0.5f) else ForgeTheme.colors.border,
                                    contentPadding = 12.dp,
                                    onClick = { onToggleCooldown(session.id, item.id, template.cooldowns.size) },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(28.dp).clip(CircleShape)
                                                .background(if (checked) ForgeTheme.colors.success else ForgeTheme.colors.surfaceElevated)
                                                .border(1.dp, if (checked) ForgeTheme.colors.success else ForgeTheme.colors.border, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (checked) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                                            Text("${item.prescription} · ${item.cue}", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    ExerciseAnimationStage(
                                        animType = item.animType,
                                        accentColor = ForgeTheme.colors.restTeal,
                                        height = 104.dp,
                                        showControls = false,
                                        compactMode = true,
                                    )
                                }
                            }
                            item {
                                Button(
                                    onClick = { showFinishDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(54.dp),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.lime, contentColor = ForgeTheme.colors.onLime),
                                ) {
                                    Text("FINISH & LOG WORKOUT", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            // === Floating Auto Rest Timer Bar ===
            AnimatedVisibility(
                visible = restTimer.running,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                val frac = (restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                ForgeCard(
                    containerColor = ForgeTheme.colors.surfaceElevated,
                    borderColor = ForgeTheme.colors.lime.copy(alpha = 0.6f),
                    contentPadding = 12.dp,
                    cornerRadius = 22.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = frac,
                            color = ForgeTheme.colors.lime,
                            strokeWidth = 4.5.dp,
                            modifier = Modifier.size(60.dp),
                        ) {
                            OdometerText(
                                text = FormatUtils.formatTimer(restTimer.remainingSeconds),
                                fontSize = 12.sp,
                                color = ForgeTheme.colors.lime,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("REST · ${restTimer.exerciseName}", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime, maxLines = 1)
                            Text(restTimer.tip, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary, maxLines = 2)
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MiniTimerBtn("-15s") { onAdjustRest(-15) }
                                MiniTimerBtn("+15s") { onAdjustRest(15) }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ForgeTheme.colors.lime)
                                    .clickable { onSkipRest() }
                                    .padding(horizontal = 18.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("SKIP", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = ForgeTheme.colors.onLime)
                            }
                        }
                    }
                }
            }
        }
    }

    // Exercise Detail Bottom Sheet
    detailGuide?.let { (guide, slot) ->
        ExerciseDetailSheet(
            guide = guide,
            currentWeightKg = sessionSets.firstOrNull { it.slotKey == slot.slotKey }?.weightKg ?: slot.defaultWeightKg,
            selectedVariation = sessionSets.firstOrNull { it.slotKey == slot.slotKey }?.variation,
            progressionRule = slot.progressionRuleText,
            recentSets = state.allSets.filter { it.exerciseId == guide.id && it.completed && !it.isWarmup },
            elbowScore = state.latestElbowScore,
            onSelectVariation = { label ->
                session?.let { onSelectVariation(it.id, slot.slotKey, guide.id, label) }
            },
            onDismiss = { detailGuide = null },
        )
    }

    // Plate Calculator Sheet
    plateCalcTarget?.let { (wt, bar) ->
        PlateCalculatorSheet(
            initialTargetKg = wt,
            defaultBarKg = bar,
            onDismiss = { plateCalcTarget = null },
        )
    }

    // Finish Dialog (quick Energy / Soreness / Elbow 1–10 sliders + World Radio rating + note)
    if (showFinishDialog) {
        FinishWorkoutDialog(
            worldRadioPrompt = if (worldRadioState.playedToday && worldRadioState.todayRating == null) worldRadioState.todayStation else null,
            worldRadioRating = worldRadioState.todayRating,
            onRateWorldRadio = onRateWorldRadio,
            onDismiss = { showFinishDialog = false },
            onConfirm = { e, s, elb, notes ->
                showFinishDialog = false
                onFinishWorkout(e, s, elb, notes)
            },
        )
    }

    // Discard Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = ForgeTheme.colors.surface,
            title = { Text("Discard workout?", color = ForgeTheme.colors.textPrimary) },
            text = { Text("Sets logged in this active session will be cleared.", color = ForgeTheme.colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDiscardWorkout(); onBack() }) {
                    Text("Discard", color = ForgeTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Post-Workout Celebration Summary!
    finishSummary?.let { sum ->
        val celebLine = remember(sum) { CoachQuotes.completionLines.random() }
        AlertDialog(
            onDismissRequest = { onDismissSummary(); onBack() },
            containerColor = ForgeTheme.colors.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = ForgeTheme.colors.gold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Workout Locked In!", color = ForgeTheme.colors.textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(celebLine, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SummaryStat("XP EARNED", "+${sum.xpEarned}", ForgeTheme.colors.lime)
                        SummaryStat("VOLUME", FormatUtils.formatVolume(sum.totalVolumeKg), ForgeTheme.colors.pullCyan)
                        SummaryStat("SETS", "${sum.completedSets}", ForgeTheme.colors.textPrimary)
                        SummaryStat("PRs", "${sum.prCount}", ForgeTheme.colors.gold)
                    }
                    if (sum.unlockedAchievements.isNotEmpty()) {
                        ForgePillBadge("🏆 Unlocked: ${sum.unlockedAchievements.joinToString(", ")}", ForgeTheme.colors.gold)
                    }
                    Text(
                        "Saved locally & backed up automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForgeTheme.colors.success,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onDismissSummary(); onBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.lime, contentColor = ForgeTheme.colors.onLime),
                    shape = RoundedCornerShape(50),
                ) { Text("AWESOME!", fontWeight = FontWeight.ExtraBold) }
            },
        )
    }
}

@Composable
private fun SetLoggerRow(
    setLog: SetLogEntity,
    isTimedSeconds: Boolean,
    accent: Color,
    onUpdate: (SetLogEntity) -> Unit,
) {
    val wt = setLog.weightKg ?: 0f
    val amount = if (isTimedSeconds) (setLog.durationSec ?: 45) else (setLog.reps ?: 8)
    var showWeightEdit by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (setLog.completed) ForgeTheme.colors.success.copy(alpha = 0.12f)
                else ForgeTheme.colors.surfaceElevated
            )
            .border(
                1.dp,
                if (setLog.isPr) ForgeTheme.colors.gold.copy(alpha = 0.7f)
                else if (setLog.completed) ForgeTheme.colors.success.copy(alpha = 0.4f)
                else ForgeTheme.colors.borderSubtle,
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = if (setLog.isWarmup) "W${setLog.setIndex}" else "S${setLog.setIndex}",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (setLog.isWarmup) ForgeTheme.colors.gold else ForgeTheme.colors.textMuted,
            modifier = Modifier.width(24.dp),
        )

        // Weight stepper (tap center value for ±1.25kg micro-plates or direct typing!)
        CompactStepper(
            valueText = "${FormatUtils.formatWeight(wt)}kg",
            onMinus = { onUpdate(setLog.copy(weightKg = (wt - 2.5f).coerceAtLeast(0f))) },
            onPlus = { onUpdate(setLog.copy(weightKg = wt + 2.5f)) },
            onValueClick = { showWeightEdit = true },
            modifier = Modifier.weight(1.1f),
        )

        // Reps or Seconds stepper
        CompactStepper(
            valueText = if (isTimedSeconds) "${amount}s" else "${amount}r",
            onMinus = {
                val delta = if (isTimedSeconds) 5 else 1
                val next = (amount - delta).coerceAtLeast(1)
                onUpdate(if (isTimedSeconds) setLog.copy(durationSec = next) else setLog.copy(reps = next))
            },
            onPlus = {
                val delta = if (isTimedSeconds) 5 else 1
                val next = amount + delta
                onUpdate(if (isTimedSeconds) setLog.copy(durationSec = next) else setLog.copy(reps = next))
            },
            modifier = Modifier.weight(0.95f),
        )

        // Checkmark button
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (setLog.completed) ForgeTheme.colors.lime else ForgeTheme.colors.surfaceHighlight)
                .border(1.dp, if (setLog.completed) ForgeTheme.colors.lime else ForgeTheme.colors.border, CircleShape)
                .clickable { onUpdate(setLog.copy(completed = !setLog.completed)) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Check,
                "Complete Set",
                tint = if (setLog.completed) ForgeTheme.colors.onLime else ForgeTheme.colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }

    if (showWeightEdit) {
        var text by remember(wt) { mutableStateOf(FormatUtils.formatWeight(wt)) }
        AlertDialog(
            onDismissRequest = { showWeightEdit = false },
            containerColor = ForgeTheme.colors.surface,
            title = { Text("Exact Weight (kg)", color = ForgeTheme.colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d*$"))) text = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text("kg (supports 1.25 micro-plates)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-5f, -2.5f, -1.25f, 1.25f, 2.5f, 5f).forEach { d ->
                            val cur = text.toFloatOrNull() ?: wt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ForgeTheme.colors.surfaceElevated)
                                    .clickable { text = FormatUtils.formatWeight((cur + d).coerceAtLeast(0f)) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    (if (d > 0) "+" else "") + FormatUtils.formatWeight(d),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (d > 0) ForgeTheme.colors.lime else ForgeTheme.colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        text.toFloatOrNull()?.let { onUpdate(setLog.copy(weightKg = it.coerceAtLeast(0f))) }
                        showWeightEdit = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.lime, contentColor = ForgeTheme.colors.onLime),
                    shape = RoundedCornerShape(50),
                ) { Text("SET", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showWeightEdit = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CompactStepper(
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onValueClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ForgeTheme.colors.background.copy(alpha = 0.55f))
            .padding(horizontal = 3.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(
            Icons.Rounded.Remove,
            null,
            tint = ForgeTheme.colors.textSecondary,
            modifier = Modifier.size(22.dp).clip(CircleShape).clickable(onClick = onMinus).padding(3.dp),
        )
        Text(
            valueText,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = ForgeTheme.colors.textPrimary,
            maxLines = 1,
            modifier = if (onValueClick != null) {
                Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onValueClick).padding(horizontal = 4.dp, vertical = 2.dp)
            } else Modifier,
        )
        Icon(
            Icons.Rounded.Add,
            null,
            tint = ForgeTheme.colors.textSecondary,
            modifier = Modifier.size(22.dp).clip(CircleShape).clickable(onClick = onPlus).padding(3.dp),
        )
    }
}

@Composable
private fun UtilityChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
private fun MiniTimerBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ForgeTheme.colors.surfaceHighlight)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textPrimary)
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = color)
        Text(label, fontSize = 9.sp, color = ForgeTheme.colors.textMuted)
    }
}

@Composable
private fun FinishWorkoutDialog(
    worldRadioPrompt: com.attan.forge.core.util.WorldStation? = null,
    worldRadioRating: Int? = null,
    onRateWorldRadio: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (energy: Int?, soreness: Int?, elbow: Int?, notes: String) -> Unit,
) {
    var energy by remember { mutableIntStateOf(7) }
    var soreness by remember { mutableIntStateOf(8) }
    var elbow by remember { mutableIntStateOf(9) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ForgeTheme.colors.surface,
        title = { Text("Quick Post-Workout Check", color = ForgeTheme.colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScoreSlider("Energy", energy, ForgeTheme.colors.lime) { energy = it }
                ScoreSlider("Freshness (10 = no soreness)", soreness, ForgeTheme.colors.pullCyan) { soreness = it }
                ScoreSlider("Elbow Tendon (10 = pain-free)", elbow, if (elbow <= 5) ForgeTheme.colors.danger else ForgeTheme.colors.success) { elbow = it }
                worldRadioPrompt?.let { ws ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ForgeTheme.colors.surfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${ws.flagEmoji} Rate ${ws.country}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForgeTheme.colors.textPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            (1..5).forEach { star ->
                                val filled = (worldRadioRating ?: 0) >= star
                                Icon(
                                    if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    "Rate $star",
                                    tint = if (filled) ForgeTheme.colors.gold else ForgeTheme.colors.textMuted,
                                    modifier = Modifier.size(22.dp).clickable { onRateWorldRadio(star) },
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (pump, form, swaps...)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(energy, soreness, elbow, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.lime, contentColor = ForgeTheme.colors.onLime),
                shape = RoundedCornerShape(50),
            ) { Text("SAVE SESSION", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep Going") } },
    )
}

@Composable
private fun ScoreSlider(label: String, value: Int, color: Color, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textSecondary)
            Text("$value / 10", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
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
