package com.attan.forge.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.ThemeMode
import com.attan.forge.ui.components.ConfettiBurstOverlay
import com.attan.forge.ui.components.SettingsBottomSheet
import com.attan.forge.ui.components.WavingFlagBackground
import com.attan.forge.ui.screens.log.LogScreen
import com.attan.forge.ui.screens.plan.PlanScreen
import com.attan.forge.ui.screens.progress.PhotoStudioScreen
import com.attan.forge.ui.screens.progress.ProgressScreen
import com.attan.forge.ui.screens.today.TodayScreen
import com.attan.forge.ui.screens.workout.LiveWorkoutScreen
import com.attan.forge.ui.viewmodel.MainViewModel

enum class BottomTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Home),
    PLAN("Plan", Icons.Rounded.CalendarMonth),
    LOG("Log", Icons.Rounded.EditNote),
    PROGRESS("Stats", Icons.AutoMirrored.Rounded.ShowChart),
}

@Composable
fun ForgeRootScaffold(vm: MainViewModel) {
    val state by vm.uiState.collectAsState()
    val selectedDay by vm.selectedDayPreview.collectAsState()
    val restTimer by vm.restTimer.collectAsState()
    val elapsedSec by vm.activeElapsedSec.collectAsState()
    val musicState by vm.musicState.collectAsState()
    val worldRadioState by vm.worldRadioState.collectAsState()
    val confettiKey by vm.confettiTrigger.collectAsState()
    val bannerMsg by vm.bannerMessage.collectAsState()
    val finishSummary by vm.finishSummary.collectAsState()

    var activeTab by remember { mutableStateOf(BottomTab.TODAY) }
    var inLiveWorkout by remember { mutableStateOf(false) }
    var inPhotoStudio by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(bannerMsg) {
        bannerMsg?.let { msg ->
            snackbarHost.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    val flagTriple = remember(worldRadioState.todayStation) {
        val ws = worldRadioState.todayStation
        Triple(Color(ws.flagColor1), Color(ws.flagColor2), Color(ws.flagColor3))
    }

    ForgeTheme(themeMode = state.prefs.themeMode, flagColors = flagTriple) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (state.prefs.themeMode == ThemeMode.WORLD_FLAG) Color(0xFF040507) else ForgeTheme.colors.background)
        ) {
            if (state.prefs.themeMode == ThemeMode.WORLD_FLAG) {
                WavingFlagBackground(
                    color1 = flagTriple.first,
                    color2 = flagTriple.second,
                    color3 = flagTriple.third,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            when {
                inLiveWorkout -> {
                    BackHandler { inLiveWorkout = false }
                    LiveWorkoutScreen(
                        state = state,
                        elapsedSec = elapsedSec,
                        restTimer = restTimer,
                        cardioWeek = vm.currentCardioWeek(),
                        musicState = musicState,
                        worldRadioState = worldRadioState,
                        finishSummary = finishSummary,
                        onBack = { inLiveWorkout = false },
                        onCycleVibeTrack = vm::cycleVibeTrack,
                        onToggleMusicPlayPause = vm::toggleMusicPlayPause,
                        onStopMusic = { vm.setVibeTrack(com.attan.forge.core.util.GymVibeTrack.OFF) },
                        onRateWorldRadio = vm::rateTodayWorldRadio,
                        onToggleWarmup = vm::toggleWarmup,
                        onToggleCooldown = vm::toggleCooldown,
                        onUpdateSet = vm::updateSet,
                        onAddExtraSet = vm::addExtraSet,
                        onSelectVariation = vm::setVariation,
                        onCardio1Done = vm::updateCardio1,
                        onToggleCardio2 = { sid, done -> vm.toggleCardio2Finisher(sid, done) },
                        onCardioPhaseSwitch = vm::onCardioPhaseSwitch,
                        onAdjustRest = vm::adjustRestTimer,
                        onSkipRest = vm::stopRestTimer,
                        onFinishWorkout = vm::finishActiveWorkout,
                        onDiscardWorkout = vm::discardActiveWorkout,
                        onDismissSummary = vm::clearFinishSummary,
                    )
                }

                inPhotoStudio -> {
                    BackHandler { inPhotoStudio = false }
                    PhotoStudioScreen(
                        state = state,
                        onSavePhoto = vm::savePhoto,
                        onDeletePhoto = vm::deletePhoto,
                        onBack = { inPhotoStudio = false },
                    )
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "tab_switch",
                        ) { tab ->
                            when (tab) {
                                BottomTab.TODAY -> TodayScreen(
                                    state = state,
                                    musicState = musicState,
                                    worldRadioState = worldRadioState,
                                    selectedDayOverride = selectedDay,
                                    onSelectDay = vm::selectDayPreview,
                                    onStartWorkout = { day -> vm.startWorkout(day) { inLiveWorkout = true } },
                                    onOpenLogTab = { activeTab = BottomTab.LOG },
                                    onOpenPhotos = { inPhotoStudio = true },
                                    onOpenSettings = {
                                        vm.refreshLocalMusicCount()
                                        showSettings = true
                                    },
                                    onToggleWorldRadio = vm::toggleWorldRadio,
                                    onRateWorldRadio = vm::rateTodayWorldRadio,
                                    onApplyWeightUpgrade = vm::saveCustomWeightOverride,
                                )
                                BottomTab.PLAN -> PlanScreen(
                                    state = state,
                                    onStartWorkout = { day -> vm.startWorkout(day) { inLiveWorkout = true } },
                                )
                                BottomTab.LOG -> LogScreen(
                                    state = state,
                                    onSaveDailyLog = vm::saveDailyLog,
                                    onSaveMeasurement = vm::saveMeasurement,
                                )
                                BottomTab.PROGRESS -> ProgressScreen(
                                    state = state,
                                    onOpenPhotoStudio = { inPhotoStudio = true },
                                )
                            }
                        }

                        // Soft AMOLED bottom fade scrim + Crisp 4-Tab Pill Bar!
                        val fadeBase = if (state.prefs.themeMode == ThemeMode.WORLD_FLAG) Color(0xFF040507) else ForgeTheme.colors.background
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.38f to fadeBase.copy(alpha = 0.94f),
                                        1f to fadeBase,
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(horizontal = 22.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(22.dp, RoundedCornerShape(50), ambientColor = Color.Black, spotColor = Color.Black)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (ForgeTheme.colors.isDark) Color(0xFF0E1117) else ForgeTheme.colors.surface)
                                    .border(1.dp, ForgeTheme.colors.border, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BottomTab.entries.forEach { tab ->
                                    val sel = activeTab == tab
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (sel) ForgeTheme.colors.lime.copy(alpha = 0.16f) else Color.Transparent)
                                            .clickable(
                                                indication = null,
                                                interactionSource = remember { MutableInteractionSource() },
                                            ) { activeTab = tab }
                                            .padding(horizontal = 18.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.textMuted,
                                            modifier = Modifier.size(21.dp),
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            tab.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.textMuted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showSettings) {
                SettingsBottomSheet(
                    state = state,
                    musicState = musicState,
                    onSetTheme = vm::setTheme,
                    onSetVibeTrack = vm::setVibeTrack,
                    onToggleMusicPlayPause = vm::toggleMusicPlayPause,
                    onSetMusicVolume = vm::setMusicVolume,
                    onSetDataSaver = vm::setMusicDataSaver,
                    onRefreshLocalMusic = vm::refreshLocalMusicCount,
                    onSetHaptics = vm::setHaptics,
                    onSetSound = vm::setSound,
                    onSetReminders = vm::setReminders,
                    onSetAutoRest = vm::setAutoRest,
                    onUpdateTargets = vm::updateTargets,
                    onSetStartDate = vm::setPlanStartDate,
                    onClearAllData = vm::clearAllData,
                    onRestoreArchive = vm::restoreLatestArchive,
                    onDismiss = { showSettings = false },
                )
            }

            ConfettiBurstOverlay(triggerKey = confettiKey)

            SnackbarHost(
                hostState = snackbarHost,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp),
            )
        }
    }
}
