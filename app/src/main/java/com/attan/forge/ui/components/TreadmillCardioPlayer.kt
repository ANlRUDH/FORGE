package com.attan.forge.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.attan.forge.data.model.AnimType
import com.attan.forge.data.model.CardioIntervalPhase
import com.attan.forge.data.model.CardioWeekPlan
import kotlinx.coroutines.delay

/**
 * Interactive live Treadmill / Zone 2 interval coach driven directly from the Google Sheet's
 * 10-week Cardio progression table!
 */
@Composable
fun TreadmillCardioPlayer(
    cardioWeek: CardioWeekPlan,
    isJogDay: Boolean,
    canSwapToIncline: Boolean,
    alreadyCompleted: Boolean,
    onPhaseSwitch: () -> Unit,
    onComplete: (type: String, minutes: Int, hrOrRpe: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var swappedToIncline by remember { mutableStateOf(false) }
    val effectiveJog = isJogDay && !swappedToIncline

    val phases: List<CardioIntervalPhase> = remember(cardioWeek, effectiveJog) {
        if (effectiveJog) {
            List(cardioWeek.jogRounds) { cardioWeek.jogPhases }.flatten()
        } else {
            listOf(CardioIntervalPhase("INCLINE WALK", 5.8f, 6f, 25 * 60, isHighEffort = false))
        }
    }

    val totalSec = remember(phases) { phases.sumOf { it.durationSec }.coerceAtLeast(60) }
    var elapsedSec by remember(phases) { mutableIntStateOf(0) }
    var running by remember(phases) { mutableStateOf(false) }
    var lastPhaseIndex by remember(phases) { mutableIntStateOf(0) }
    var selectedRpe by remember { mutableStateOf("RPE 6 · Zone 2") }

    // Find current phase & time left in phase
    var acc = 0
    var activePhaseIdx = phases.lastIndex
    var remainingInPhase = 0
    for (i in phases.indices) {
        val dur = phases[i].durationSec
        if (elapsedSec < acc + dur) {
            activePhaseIdx = i
            remainingInPhase = (acc + dur) - elapsedSec
            break
        }
        acc += dur
    }
    val activePhase = phases[activePhaseIdx]
    val roundNum = if (cardioWeek.jogPhases.isNotEmpty() && effectiveJog) {
        (activePhaseIdx / cardioWeek.jogPhases.size) + 1
    } else 1

    LaunchedEffect(running, totalSec) {
        while (running && elapsedSec < totalSec) {
            delay(1000L)
            elapsedSec += 1
        }
        if (elapsedSec >= totalSec && running) {
            running = false
            onPhaseSwitch()
        }
    }

    LaunchedEffect(activePhaseIdx) {
        if (running && activePhaseIdx != lastPhaseIndex) {
            onPhaseSwitch()
        }
        lastPhaseIndex = activePhaseIdx
    }

    val accent = if (activePhase.isHighEffort) ForgeTheme.colors.pushOrange else ForgeTheme.colors.restTeal

    ForgeCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = if (alreadyCompleted) ForgeTheme.colors.success.copy(alpha = 0.5f) else accent.copy(alpha = 0.4f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                ForgePillBadge(
                    text = if (effectiveJog) "${cardioWeek.weekRangeLabel} · ${cardioWeek.jogDayTitle}" else "LOW-IMPACT ZONE 2",
                    accent = accent,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (effectiveJog) cardioWeek.jogDayDescription else cardioWeek.lowImpactDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ForgeTheme.colors.textSecondary,
                )
            }
            if (canSwapToIncline) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ForgeTheme.colors.surfaceElevated)
                        .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(12.dp))
                        .clickable {
                            swappedToIncline = !swappedToIncline
                            running = false
                            elapsedSec = 0
                        }
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SwapHoriz, null, tint = ForgeTheme.colors.lime, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (swappedToIncline) "Jog" else "Shins?",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForgeTheme.colors.lime,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        ExerciseAnimationStage(
            animType = AnimType.CARDIO_WALK_JOG,
            accentColor = accent,
            height = 148.dp,
            showControls = false,
            compactMode = true,
            cardioInclinePct = activePhase.inclinePercent,
            cardioIsJog = activePhase.isHighEffort,
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ForgeTheme.colors.surfaceElevated)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    activePhase.label + if (effectiveJog && cardioWeek.jogRounds > 1) " · R$roundNum/${cardioWeek.jogRounds}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                OdometerText(
                    text = FormatUtils.formatTimer(remainingInPhase),
                    color = ForgeTheme.colors.textPrimary,
                    fontSize = 32.sp,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("TREADMILL TARGET", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                Text(
                    "${FormatUtils.formatWeight(activePhase.speedKmh)} km/h · ${FormatUtils.formatWeight(activePhase.inclinePercent)}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = accent,
                )
                Text(
                    "Total left: ${FormatUtils.formatTimer((totalSec - elapsedSec).coerceAtLeast(0))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ForgeTheme.colors.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("RPE 5 · Easy", "RPE 6 · Zone 2", "RPE 8 · Hard").forEach { rpe ->
                val sel = selectedRpe == rpe
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) accent.copy(alpha = 0.22f) else ForgeTheme.colors.surfaceElevated)
                        .border(1.dp, if (sel) accent else ForgeTheme.colors.border, RoundedCornerShape(50))
                        .clickable { selectedRpe = rpe }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        rpe,
                        fontSize = 10.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) accent else ForgeTheme.colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable { running = !running },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Start/Pause",
                    tint = ForgeTheme.colors.onLime,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (phases.size > 1 && activePhaseIdx < phases.lastIndex) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(ForgeTheme.colors.surfaceElevated)
                        .border(1.dp, ForgeTheme.colors.border, CircleShape)
                        .clickable {
                            // Jump directly to start of the next interval phase
                            var sumDur = 0
                            for (k in 0..activePhaseIdx) sumDur += phases[k].durationSec
                            elapsedSec = sumDur.coerceAtMost(totalSec)
                            onPhaseSwitch()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next interval", tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ForgeTheme.colors.surfaceElevated)
                    .border(1.dp, ForgeTheme.colors.border, CircleShape)
                    .clickable {
                        running = false
                        elapsedSec = 0
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = ForgeTheme.colors.textSecondary, modifier = Modifier.size(19.dp))
            }
            Button(
                onClick = {
                    val mins = if (elapsedSec >= 60) {
                        ((elapsedSec + 30) / 60).coerceAtLeast(1)
                    } else {
                        (totalSec / 60).coerceAtLeast(1)
                    }
                    onComplete(
                        if (effectiveJog) cardioWeek.jogDayTitle else "Incline Walk Zone 2",
                        mins,
                        selectedRpe,
                    )
                },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (alreadyCompleted) ForgeTheme.colors.success else ForgeTheme.colors.lime,
                    contentColor = ForgeTheme.colors.onLime,
                ),
            ) {
                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (alreadyCompleted) "Cardio Logged!" else "Mark Done", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
