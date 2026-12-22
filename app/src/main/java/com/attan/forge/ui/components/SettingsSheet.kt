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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.theme.ThemeMode
import com.attan.forge.core.util.GymVibeTrack
import com.attan.forge.core.util.MusicPlaybackStatus
import com.attan.forge.core.util.MusicState
import com.attan.forge.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    state: MainUiState,
    musicState: MusicState,
    onSetTheme: (ThemeMode) -> Unit,
    onSetVibeTrack: (GymVibeTrack) -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetDataSaver: (Boolean) -> Unit,
    onRefreshLocalMusic: () -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetReminders: (Boolean) -> Unit,
    onSetAutoRest: (Boolean) -> Unit,
    onUpdateTargets: (Int, Int, Int) -> Unit,
    onSetStartDate: (String) -> Unit,
    onClearAllData: () -> Unit,
    onRestoreArchive: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showClearDialog by remember { mutableStateOf(false) }
    var kcalText by remember(state.prefs.targetCaloriesKcal) { mutableStateOf(state.prefs.targetCaloriesKcal.toString()) }
    var protText by remember(state.prefs.targetProteinG) { mutableStateOf(state.prefs.targetProteinG.toString()) }
    var stepsText by remember(state.prefs.targetSteps) { mutableStateOf(state.prefs.targetSteps.toString()) }
    var startDateText by remember(state.prefs.planStartDate) { mutableStateOf(state.prefs.planStartDate) }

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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Settings & Audio", style = MaterialTheme.typography.headlineLarge, color = ForgeTheme.colors.textPrimary)

            // 7-Day Recovery Vault Banner (only shown if a reset archive exists!)
            state.activeArchives.firstOrNull()?.let { arch ->
                ForgeCard(
                    containerColor = ForgeTheme.colors.gold.copy(alpha = 0.12f),
                    borderColor = ForgeTheme.colors.gold.copy(alpha = 0.5f),
                    contentPadding = 14.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Restore, null, tint = ForgeTheme.colors.gold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("7-Day Recovery Vault", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.gold)
                            Text(
                                "${arch.dailyLogCount} daily logs · ${arch.sessionCount} workouts · ${arch.photoCount} photos (${arch.daysRemaining}d left)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForgeTheme.colors.textPrimary,
                            )
                        }
                        Button(
                            onClick = onRestoreArchive,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.gold, contentColor = ForgeTheme.colors.onLime),
                        ) { Text("Restore", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            // Theme Picker (AMOLED first!)
            ForgeCard(contentPadding = 14.dp) {
                Text("Display (Pixel 4 OLED)", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ThemeMode.AMOLED to "AMOLED",
                        ThemeMode.OBSIDIAN to "Obsidian",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.WORLD_FLAG to "Flag",
                    ).forEach { (mode, label) ->
                        val sel = state.prefs.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.surfaceElevated)
                                .border(1.dp, if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.border, RoundedCornerShape(12.dp))
                                .clickable { onSetTheme(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (state.prefs.themeMode == ThemeMode.WORLD_FLAG) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tinted with today's World Radio country flag (changes every day!)",
                        fontSize = 10.sp,
                        color = ForgeTheme.colors.textMuted,
                    )
                }
            }

            // 24/7 Live Workout Radio + Offline Folder Card
            ForgeCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Radio, null, tint = ForgeTheme.colors.lime, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(7.dp))
                        Column {
                            Text("Workout Radio (24/7)", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                            Text("Non-stop multi-hour streams · zero loops", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                        }
                    }
                    if (musicState.track != GymVibeTrack.OFF) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ForgeTheme.colors.surfaceElevated)
                                .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(50))
                                .clickable { onSetVibeTrack(GymVibeTrack.OFF) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text("Mute", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ForgeTheme.colors.textSecondary)
                        }
                    }
                }

                // Live Now Playing Strip
                if (musicState.track != GymVibeTrack.OFF) {
                    Spacer(Modifier.height(10.dp))
                    val statusColor = when (musicState.status) {
                        MusicPlaybackStatus.PLAYING -> ForgeTheme.colors.success
                        MusicPlaybackStatus.BUFFERING -> ForgeTheme.colors.gold
                        MusicPlaybackStatus.ERROR -> ForgeTheme.colors.danger
                        else -> ForgeTheme.colors.textMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusColor.copy(alpha = 0.11f))
                            .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (musicState.status) {
                            MusicPlaybackStatus.BUFFERING -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = ForgeTheme.colors.gold,
                                strokeWidth = 2.dp,
                            )
                            MusicPlaybackStatus.PLAYING -> Icon(Icons.Rounded.GraphicEq, null, tint = ForgeTheme.colors.success, modifier = Modifier.size(18.dp))
                            else -> Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(statusColor))
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val head = when (musicState.status) {
                                MusicPlaybackStatus.PLAYING -> if (musicState.track.isOfflineFolder) "OFFLINE · ${musicState.track.label}" else "LIVE · ${musicState.track.label}"
                                MusicPlaybackStatus.BUFFERING -> "BUFFERING · ${musicState.track.label}"
                                MusicPlaybackStatus.PAUSED -> "PAUSED · ${musicState.track.label}"
                                MusicPlaybackStatus.ERROR -> "ERROR · ${musicState.track.label}"
                                MusicPlaybackStatus.IDLE -> musicState.track.label
                            }
                            Text(head, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = statusColor, fontFamily = JetBrainsMonoFamily)
                            Text(
                                text = musicState.errorMessage ?: musicState.nowPlaying.ifBlank { musicState.track.subtitle },
                                style = MaterialTheme.typography.labelSmall,
                                color = ForgeTheme.colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(ForgeTheme.colors.surfaceElevated)
                                .clickable(onClick = onToggleMusicPlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (musicState.status == MusicPlaybackStatus.PLAYING || musicState.status == MusicPlaybackStatus.BUFFERING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or pause",
                                tint = ForgeTheme.colors.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(ForgeTheme.colors.surfaceElevated)
                                .clickable { onSetVibeTrack(GymVibeTrack.OFF) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Stop, "Stop", tint = ForgeTheme.colors.textMuted, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                // 2-Column Live Station Grid
                Spacer(Modifier.height(10.dp))
                val liveStations = remember {
                    GymVibeTrack.entries.filter { it != GymVibeTrack.OFF && !it.isOfflineFolder }
                }
                liveStations.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { st ->
                            val sel = musicState.track == st
                            StationTile(
                                station = st,
                                selected = sel,
                                dataSaver = musicState.dataSaver,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (sel && musicState.status == MusicPlaybackStatus.ERROR) {
                                        onSetVibeTrack(st)
                                    } else if (sel) {
                                        onToggleMusicPlayPause()
                                    } else {
                                        onSetVibeTrack(st)
                                    }
                                },
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // Offline Local Mixes Row (for basement gyms with zero signal!)
                val offlineSel = musicState.track == GymVibeTrack.OFFLINE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (offlineSel) ForgeTheme.colors.lime.copy(alpha = 0.14f) else ForgeTheme.colors.surfaceElevated)
                        .border(1.dp, if (offlineSel) ForgeTheme.colors.lime else ForgeTheme.colors.border, RoundedCornerShape(12.dp))
                        .clickable { onSetVibeTrack(GymVibeTrack.OFFLINE) }
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = if (offlineSel) ForgeTheme.colors.lime else ForgeTheme.colors.pullCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Local Offline Mixes (${musicState.localFileCount} files)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (offlineSel) ForgeTheme.colors.lime else ForgeTheme.colors.textPrimary,
                        )
                        Text(
                            "Drop MP3/M4A mixes into Android/data/com.attan.forge/files/workout_music/",
                            fontSize = 9.sp,
                            color = ForgeTheme.colors.textMuted,
                            lineHeight = 12.sp,
                        )
                    }
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Rescan folder",
                        tint = ForgeTheme.colors.textSecondary,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefreshLocalMusic)
                            .padding(5.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))
                SettingToggle("Data Saver (64k AAC on SomaFM)", musicState.dataSaver, onSetDataSaver)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Music Volume", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                    Text("${(musicState.volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, color = ForgeTheme.colors.textSecondary)
                }
                Slider(
                    value = musicState.volume,
                    onValueChange = onSetMusicVolume,
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(ForgeTheme.colors.lime)
                                .border(2.dp, ForgeTheme.colors.background, CircleShape)
                        )
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            modifier = Modifier.height(5.dp),
                            drawStopIndicator = null,
                            thumbTrackGapSize = 2.dp,
                            colors = SliderDefaults.colors(
                                activeTrackColor = ForgeTheme.colors.lime,
                                inactiveTrackColor = ForgeTheme.colors.surfaceHighlight,
                            ),
                        )
                    },
                )
                Text(
                    "Plays in background with lockscreen & earbud controls. Pauses automatically on calls or when earbuds disconnect.",
                    fontSize = 10.sp,
                    color = ForgeTheme.colors.textMuted,
                    lineHeight = 13.sp,
                )
            }

            // Experience Toggles
            ForgeCard(contentPadding = 14.dp) {
                Text("Experience & Reminders", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                SettingToggle("Funny Check-In Notifications", state.prefs.remindersEnabled, onSetReminders)
                SettingToggle("Sound Effects (Check / PR / Cardio)", state.prefs.soundEnabled, onSetSound)
                SettingToggle("Haptics (Set / Rest / PR)", state.prefs.hapticsEnabled, onSetHaptics)
                SettingToggle("Auto-start Rest Timer", state.prefs.autoStartRestTimer, onSetAutoRest)
            }

            // Daily Targets
            ForgeCard(contentPadding = 14.dp) {
                Text("Targets & Start Date", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(kcalText, { kcalText = it }, label = { Text("Kcal") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(protText, { protText = it }, label = { Text("Protein") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(stepsText, { stepsText = it }, label = { Text("Steps") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(startDateText, { startDateText = it }, label = { Text("Plan Start (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onUpdateTargets(kcalText.toIntOrNull() ?: 2200, protText.toIntOrNull() ?: 140, stepsText.toIntOrNull() ?: 9000)
                        if (startDateText.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) onSetStartDate(startDateText)
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.pullCyan, contentColor = ForgeTheme.colors.onLime),
                ) { Text("Save Targets", fontWeight = FontWeight.Bold) }
            }

            // Soft Reset (7-day vault!)
            ForgeCard(borderColor = ForgeTheme.colors.danger.copy(alpha = 0.4f), contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showClearDialog = true },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, tint = ForgeTheme.colors.danger)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reset Logged Data", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.danger)
                        Text("Cleared from app immediately · recoverable for 7 days (gone on uninstall)", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.textMuted)
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = ForgeTheme.colors.surface,
            title = { Text("Reset logs?", color = ForgeTheme.colors.textPrimary) },
            text = { Text("Your logs & photos will be cleared from the app and kept secretly inside the 7-day Recovery Vault. Uninstalling FORGE deletes them permanently.", color = ForgeTheme.colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false; onClearAllData() }) {
                    Text("Reset (7-day vault)", color = ForgeTheme.colors.danger)
                }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StationTile(
    station: GymVibeTrack,
    selected: Boolean,
    dataSaver: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ForgeTheme.colors.lime.copy(alpha = 0.16f) else ForgeTheme.colors.surfaceElevated)
            .border(1.dp, if (selected) ForgeTheme.colors.lime else ForgeTheme.colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                station.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) ForgeTheme.colors.lime else ForgeTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            station.badgeLabel?.let { tag ->
                val pillColor = when {
                    selected -> ForgeTheme.colors.lime
                    station.adFree -> ForgeTheme.colors.success
                    tag == "AFRICA" -> ForgeTheme.colors.gold
                    tag == "ARABIC" -> ForgeTheme.colors.pushOrange
                    tag == "EUROPE" -> ForgeTheme.colors.pullCyan
                    tag == "JAPAN" -> ForgeTheme.colors.legsViolet
                    else -> ForgeTheme.colors.textSecondary
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pillColor.copy(alpha = if (selected) 0.25f else 0.14f))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(tag, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = pillColor)
                }
            }
        }
        Text(
            station.subtitle,
            fontSize = 9.sp,
            color = ForgeTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            station.effectiveBitrateLabel(dataSaver),
            fontSize = 8.sp,
            fontFamily = JetBrainsMonoFamily,
            color = ForgeTheme.colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ForgeTheme.colors.onLime, checkedTrackColor = ForgeTheme.colors.lime),
        )
    }
}
