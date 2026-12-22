package com.attan.forge.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.attan.forge.ForgeApp
import com.attan.forge.core.theme.ThemeMode
import com.attan.forge.core.util.CoachQuotes
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.core.util.GymVibeTrack
import com.attan.forge.core.util.MusicPlaybackStatus
import com.attan.forge.core.util.MusicState
import com.attan.forge.core.util.WorldRadioManager
import com.attan.forge.core.util.WorldRadioUiState
import com.attan.forge.data.db.AchievementEntity
import com.attan.forge.data.db.DailyLogEntity
import com.attan.forge.data.db.ExerciseOverrideEntity
import com.attan.forge.data.db.MeasurementEntity
import com.attan.forge.data.db.PhotoEntryEntity
import com.attan.forge.data.db.SetLogEntity
import com.attan.forge.data.db.WorkoutSessionEntity
import com.attan.forge.data.model.ActiveRank
import com.attan.forge.data.model.ProgressionAlert
import com.attan.forge.data.repository.ExportResult
import com.attan.forge.data.repository.ForgeRepository
import com.attan.forge.data.repository.ResetArchiveInfo
import com.attan.forge.data.repository.UserPreferences
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.service.RestTimerService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RestTimerState(
    val running: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 0,
    val exerciseName: String = "",
    val tip: String = "",
)

data class MainUiState(
    val prefs: UserPreferences = UserPreferences(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val activeSession: WorkoutSessionEntity? = null,
    val allSets: List<SetLogEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val measurements: List<MeasurementEntity> = emptyList(),
    val photos: List<PhotoEntryEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val overrides: List<ExerciseOverrideEntity> = emptyList(),
    val totalXp: Int = 0,
    val rank: ActiveRank = ActiveRank(1, "Gym Rookie", 0, 0, 300),
    val currentStreakDays: Int = 0,
    val totalWorkoutsCompleted: Int = 0,
    val totalVolumeKg: Float = 0f,
    val progressionAlerts: List<ProgressionAlert> = emptyList(),
    val latestElbowScore: Int? = null,
    val rollingWeightMap: Map<LocalDate, Float?> = emptyMap(),
    val lastExportResult: ExportResult? = null,
    val activeArchives: List<ResetArchiveInfo> = emptyList(),
)

private data class RawDataBundle(
    val prefs: UserPreferences,
    val sessions: List<WorkoutSessionEntity>,
    val sets: List<SetLogEntity>,
    val logs: List<DailyLogEntity>,
    val measurements: List<MeasurementEntity>,
    val photos: List<PhotoEntryEntity>,
    val achievements: List<AchievementEntity>,
    val overrides: List<ExerciseOverrideEntity>,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ForgeApp
    val repository: ForgeRepository = app.repository

    private val _selectedDayPreview = MutableStateFlow<Int?>(null)
    val selectedDayPreview: StateFlow<Int?> = _selectedDayPreview.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _finishSummary = MutableStateFlow<ForgeRepository.FinishSummary?>(null)
    val finishSummary: StateFlow<ForgeRepository.FinishSummary?> = _finishSummary.asStateFlow()

    private val _activeElapsedSec = MutableStateFlow(0)
    val activeElapsedSec: StateFlow<Int> = _activeElapsedSec.asStateFlow()

    val musicState: StateFlow<MusicState> = app.sounds.musicState
    val worldRadioState: StateFlow<WorldRadioUiState> = WorldRadioManager.uiState

    private var restJob: Job? = null
    private var elapsedJob: Job? = null

    private val rawBundleFlow = combine(
        repository.preferencesFlow,
        repository.allSessionsFlow,
        repository.allSetsFlow,
        repository.allDailyLogsFlow,
    ) { prefs, sessions, sets, logs ->
        RawDataBundle(prefs, sessions, sets, logs, emptyList(), emptyList(), emptyList(), emptyList())
    }.combine(
        combine(
            repository.allMeasurementsFlow,
            repository.allPhotosFlow,
            repository.achievementsFlow,
            repository.overridesFlow,
        ) { meas, photos, ach, ov ->
            listOf(meas, photos, ach, ov)
        }
    ) { base, tail ->
        @Suppress("UNCHECKED_CAST")
        base.copy(
            measurements = tail[0] as List<MeasurementEntity>,
            photos = tail[1] as List<PhotoEntryEntity>,
            achievements = tail[2] as List<AchievementEntity>,
            overrides = tail[3] as List<ExerciseOverrideEntity>,
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        rawBundleFlow,
        repository.activeSessionFlow,
        repository.activeArchives,
    ) { bundle, activeSession, archives ->
        app.haptics.enabled = bundle.prefs.hapticsEnabled
        app.sounds.enabled = bundle.prefs.soundEnabled
        val stats = repository.computeDashboardStats(
            bundle.sessions, bundle.logs, bundle.measurements, bundle.photos, bundle.achievements
        )
        MainUiState(
            prefs = bundle.prefs,
            sessions = bundle.sessions,
            activeSession = activeSession,
            allSets = bundle.sets,
            dailyLogs = bundle.logs,
            measurements = bundle.measurements,
            photos = bundle.photos,
            achievements = bundle.achievements,
            overrides = bundle.overrides,
            totalXp = stats.totalXp,
            rank = stats.rank,
            currentStreakDays = stats.currentStreakDays,
            totalWorkoutsCompleted = stats.totalWorkoutsCompleted,
            totalVolumeKg = stats.totalVolumeKg,
            progressionAlerts = stats.progressionAlerts,
            latestElbowScore = stats.latestElbowScore,
            rollingWeightMap = stats.rollingWeightMap,
            activeArchives = archives,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    init {
        viewModelScope.launch {
            repository.activeSessionFlow.collect { session ->
                elapsedJob?.cancel()
                if (session != null && session.status == "InProgress") {
                    elapsedJob = viewModelScope.launch {
                        while (true) {
                            _activeElapsedSec.value = ((System.currentTimeMillis() - session.startedAtMs) / 1000L).toInt().coerceAtLeast(0)
                            delay(1000L)
                        }
                    }
                } else {
                    _activeElapsedSec.value = 0
                }
            }
        }
    }

    fun selectDayPreview(dayNumber: Int) {
        app.haptics.tap()
        _selectedDayPreview.value = dayNumber
    }

    fun showMessage(msg: String) {
        _bannerMessage.value = msg
    }

    fun clearMessage() {
        _bannerMessage.value = null
    }

    fun clearFinishSummary() {
        _finishSummary.value = null
    }

    fun triggerConfetti() {
        _confettiTrigger.value += 1
    }

    // --- Workout Actions ---
    fun startWorkout(dayNumber: Int, onReady: () -> Unit) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.startOrResumeWorkout(dayNumber)
            onReady()
        }
    }

    fun toggleWarmup(sessionId: Long, itemId: String, totalWarmups: Int) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.toggleWarmupCheck(sessionId, itemId, totalWarmups)
        }
    }

    fun toggleCooldown(sessionId: Long, itemId: String, totalCooldowns: Int) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.toggleCooldownCheck(sessionId, itemId, totalCooldowns)
        }
    }

    fun updateSet(setLog: SetLogEntity, restSecondsOnComplete: Int? = null) {
        val wasCompleted = uiState.value.allSets.firstOrNull { it.id == setLog.id }?.completed ?: false
        viewModelScope.launch {
            repository.updateSet(setLog)
            if (setLog.completed && !wasCompleted) {
                app.haptics.setComplete()
                app.sounds.setCheck()
                if (setLog.isPr) {
                    app.haptics.prCelebration()
                    app.sounds.prFanfare()
                    triggerConfetti()
                    showMessage("NEW PR on ${setLog.exerciseName}! +50 Bonus XP")
                }
                if (restSecondsOnComplete != null && restSecondsOnComplete > 0 && uiState.value.prefs.autoStartRestTimer) {
                    startRestTimer(restSecondsOnComplete, setLog.exerciseName)
                }
            }
        }
    }

    fun addExtraSet(sessionId: Long, templateSet: SetLogEntity) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.addExtraSet(sessionId, templateSet)
        }
    }

    fun setVariation(sessionId: Long, slotKey: String, exerciseId: String, variationLabel: String) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.setVariationForSlot(sessionId, slotKey, exerciseId, variationLabel)
            showMessage("Switched to $variationLabel")
        }
    }

    fun updateCardio1(sessionId: Long, type: String, minutes: Int, hrOrRpe: String) {
        app.haptics.setComplete()
        viewModelScope.launch {
            repository.updateSessionCardio(
                sessionId = sessionId,
                cardio1Completed = true,
                cardio1Type = type,
                cardio1Minutes = minutes,
                cardio1HrOrRpe = hrOrRpe,
            )
            showMessage("Cardio 1 logged ($minutes min)!")
        }
    }

    fun toggleCardio2Finisher(sessionId: Long, completed: Boolean, minutes: Int = 15) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.updateSessionCardio(
                sessionId = sessionId,
                cardio2Completed = completed,
                cardio2Minutes = if (completed) minutes else 0,
            )
        }
    }

    fun finishActiveWorkout(energy: Int?, soreness: Int?, elbow: Int?, notes: String) {
        val active = uiState.value.activeSession ?: return
        stopRestTimer()
        viewModelScope.launch {
            val summary = repository.finishSession(active.id, energy, soreness, elbow, notes)
            if (summary != null) {
                app.haptics.prCelebration()
                app.sounds.workoutComplete()
                triggerConfetti()
                _finishSummary.value = summary
            }
        }
    }

    fun discardActiveWorkout() {
        val active = uiState.value.activeSession ?: return
        stopRestTimer()
        viewModelScope.launch {
            repository.discardActiveSession(active.id)
            showMessage("Workout discarded")
        }
    }

    // --- Rest Timer ---
    fun startRestTimer(seconds: Int, exerciseName: String) {
        restJob?.cancel()
        val tip = CoachQuotes.restTips.random()
        _restTimer.value = RestTimerState(
            running = true,
            totalSeconds = seconds,
            remainingSeconds = seconds,
            exerciseName = exerciseName,
            tip = tip,
        )
        restJob = viewModelScope.launch {
            while (_restTimer.value.remainingSeconds > 0 && _restTimer.value.running) {
                val left = _restTimer.value.remainingSeconds
                RestTimerService.update(app, "Rest · $exerciseName", left, "Next set coming up!")
                if (left in 1..3) {
                    app.haptics.countdownTick()
                    app.sounds.beepTick()
                }
                delay(1000L)
                _restTimer.value = _restTimer.value.copy(remainingSeconds = (left - 1).coerceAtLeast(0))
            }
            if (_restTimer.value.remainingSeconds == 0 && _restTimer.value.running) {
                app.haptics.timerDone()
                app.sounds.restDone()
                _restTimer.value = RestTimerState()
                RestTimerService.stop(app)
                showMessage("Rest done — time for your next set!")
            }
        }
    }

    fun adjustRestTimer(deltaSec: Int) {
        app.haptics.tap()
        val cur = _restTimer.value
        val next = (cur.remainingSeconds + deltaSec).coerceIn(5, 600)
        _restTimer.value = cur.copy(
            remainingSeconds = next,
            totalSeconds = maxOf(cur.totalSeconds, next),
        )
    }

    fun stopRestTimer() {
        restJob?.cancel()
        _restTimer.value = RestTimerState()
        RestTimerService.stop(app)
    }

    fun onCardioPhaseSwitch() {
        app.haptics.cardioPhaseSwitch()
        app.sounds.phaseSwitch()
    }

    // --- Daily Log, Measurements & Photos ---
    fun saveDailyLog(log: DailyLogEntity) {
        app.haptics.setComplete()
        viewModelScope.launch {
            repository.saveDailyLog(log)
            showMessage("Daily log saved!")
        }
    }

    fun saveMeasurement(measurement: MeasurementEntity) {
        app.haptics.setComplete()
        triggerConfetti()
        viewModelScope.launch {
            repository.saveMeasurement(measurement)
            showMessage("Weekly measurements saved!")
        }
    }

    fun savePhoto(date: String, poseId: String, poseName: String, subShot: String, filePath: String) {
        app.haptics.setComplete()
        app.sounds.shutter()
        viewModelScope.launch {
            repository.savePhotoEntry(date, poseId, poseName, subShot, filePath)
            showMessage("$poseName ($subShot) saved!")
        }
    }

    fun setVibeTrack(track: GymVibeTrack) {
        app.haptics.tap()
        app.sounds.setVibeTrack(track)
    }

    fun toggleMusicPlayPause() {
        app.haptics.tap()
        if (musicState.value.track == GymVibeTrack.OFF) {
            app.sounds.setVibeTrack(GymVibeTrack.PHONK)
        } else {
            app.sounds.togglePlayPause()
        }
    }

    fun toggleWorldRadio() {
        app.haptics.tap()
        val ms = musicState.value
        if (ms.isWorldRadio && (ms.status == MusicPlaybackStatus.PLAYING || ms.status == MusicPlaybackStatus.BUFFERING)) {
            app.sounds.stopMusic()
        } else {
            app.sounds.playWorldRadio()
        }
    }

    fun rateTodayWorldRadio(rating: Int) {
        app.haptics.setComplete()
        val country = WorldRadioManager.uiState.value.todayStation.country
        WorldRadioManager.rateToday(app, rating)
        repository.scheduleAutoExport()
        showMessage("Rated $country $rating/5 ★")
    }

    fun cycleVibeTrack() {
        val ms = musicState.value
        if (ms.isWorldRadio) {
            // Switch straight into the 8 regular gym radios without skipping the World Radio country!
            setVibeTrack(GymVibeTrack.PHONK)
            showMessage("Switched to Workout Radio: Phonk Nation")
            return
        }
        val localCount = app.sounds.refreshLocalFileCount()
        val entries = GymVibeTrack.entries.filter { !it.isOfflineFolder || localCount > 0 }
        val cur = ms.track
        val next = entries[(entries.indexOf(cur).coerceAtLeast(0) + 1) % entries.size]
        setVibeTrack(next)
        if (next != GymVibeTrack.OFF) {
            showMessage("Radio: ${next.label} · ${next.effectiveBitrateLabel(ms.dataSaver)}")
        }
    }

    fun setMusicVolume(vol: Float) {
        app.sounds.setMusicVolume(vol)
    }

    fun setMusicDataSaver(enabled: Boolean) {
        app.haptics.tap()
        app.sounds.setDataSaver(enabled)
        showMessage(if (enabled) "Data Saver ON (64k AAC on SomaFM)" else "Standard stream quality ON")
    }

    fun refreshLocalMusicCount() {
        app.sounds.refreshLocalFileCount()
    }

    fun setReminders(enabled: Boolean) = viewModelScope.launch {
        repository.setRemindersEnabled(enabled)
        showMessage(if (enabled) "Funny nudges ON!" else "Reminders muted")
    }

    fun restoreLatestArchive() {
        viewModelScope.launch {
            val res = repository.restoreLatestArchive()
            res.onSuccess {
                triggerConfetti()
                app.sounds.prFanfare()
                showMessage(it)
            }.onFailure {
                showMessage("Restore failed: ${it.message}")
            }
        }
    }

    fun deletePhoto(id: Long) {
        viewModelScope.launch {
            repository.deletePhoto(id)
            showMessage("Photo removed")
        }
    }

    // --- Preferences & Agent Hub ---
    fun setTheme(mode: ThemeMode) {
        app.haptics.tap()
        viewModelScope.launch { repository.updateTheme(mode) }
    }

    fun setDay5OhpFirst(enabled: Boolean) {
        app.haptics.tap()
        viewModelScope.launch {
            repository.setDay5OhpFirst(enabled)
            showMessage(if (enabled) "Day 5: OHP first while fresh!" else "Day 5: Bench press first")
        }
    }

    fun setHaptics(enabled: Boolean) = viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    fun setSound(enabled: Boolean) = viewModelScope.launch { repository.setSoundEnabled(enabled) }
    fun setAutoRest(enabled: Boolean) = viewModelScope.launch { repository.setAutoRestTimer(enabled) }
    fun setPlanStartDate(iso: String) = viewModelScope.launch {
        repository.setPlanStartDate(iso)
        showMessage("Start date updated to $iso")
    }

    fun updateTargets(kcal: Int, protein: Int, steps: Int) = viewModelScope.launch {
        repository.updateTargets(kcal, protein, steps)
        showMessage("Daily targets updated")
    }

    fun exportNow() {
        app.haptics.tap()
        viewModelScope.launch {
            val res = repository.runManualExport()
            if (res.success) {
                app.haptics.setComplete()
                showMessage("Exported 6 files to Documents/ForgeWorkout/")
            } else {
                showMessage("Export warning: ${res.error}")
            }
        }
    }

    fun copyLlmDigest(context: Context) {
        app.haptics.tap()
        viewModelScope.launch {
            val snapshot = repository.buildAgentSnapshot()
            val text = repository.exportManager.buildSummaryText(snapshot)
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("FORGE AI Summary", text))
            showMessage("LLM Summary copied! Paste into Gemini / Claude / Codex.")
        }
    }

    fun shareZip(context: Context, includePhotos: Boolean = false) {
        app.haptics.tap()
        viewModelScope.launch {
            val snapshot = repository.buildAgentSnapshot()
            val uri = repository.exportManager.buildShareZipUri(snapshot, includePhotos)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "FORGE Workout Logs (${snapshot.exportedAtIso.take(10)})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "Share FORGE Logs Bundle"))
        }
    }

    fun importAgentPatch(jsonText: String) {
        viewModelScope.launch {
            val res = repository.importAgentPlanOverride(jsonText)
            res.onSuccess {
                triggerConfetti()
                showMessage("Imported plan patch! $it")
            }.onFailure {
                showMessage("Invalid patch JSON: ${it.message}")
            }
        }
    }

    fun saveCustomWeightOverride(exerciseId: String, kg: Float) {
        viewModelScope.launch {
            repository.saveExerciseOverride(exerciseId, kg, null, null)
            showMessage("Target updated to ${FormatUtils.formatWeight(kg)} kg!")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            val arch = repository.clearAllUserData()
            showMessage(
                if (arch != null) "Logs reset (saved in 7-day vault — uninstall clears permanently)."
                else "All workout logs cleared."
            )
        }
    }

    fun currentCardioWeek(today: LocalDate = LocalDate.now()) =
        WorkoutPlanSeed.cardioForWeek(
            FormatUtils.planWeekNumberForDate(today, FormatUtils.parseDate(uiState.value.prefs.planStartDate))
        )
}
