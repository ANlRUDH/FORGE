package com.attan.forge.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.attan.forge.core.theme.ThemeMode
import com.attan.forge.core.util.FormatUtils
import com.attan.forge.core.util.WorldRadioManager
import com.attan.forge.data.db.AchievementEntity
import com.attan.forge.data.db.DailyLogEntity
import com.attan.forge.data.db.ExerciseOverrideEntity
import com.attan.forge.data.db.ForgeDatabase
import com.attan.forge.data.db.MeasurementEntity
import com.attan.forge.data.db.PhotoEntryEntity
import com.attan.forge.data.db.SetLogEntity
import com.attan.forge.data.db.WorkoutSessionEntity
import com.attan.forge.data.model.ActiveRank
import com.attan.forge.data.model.AgentDailyLog
import com.attan.forge.data.model.AgentExerciseOverride
import com.attan.forge.data.model.AgentExportSnapshot
import com.attan.forge.data.model.AgentGamificationSummary
import com.attan.forge.data.model.AgentKpiSummary
import com.attan.forge.data.model.AgentMeasurement
import com.attan.forge.data.model.AgentPhotoMetadata
import com.attan.forge.data.model.AgentPlanSummary
import com.attan.forge.data.model.AgentSetLog
import com.attan.forge.data.model.AgentWorkoutSession
import com.attan.forge.data.model.AgentWorldRadioRating
import com.attan.forge.data.model.PlanOverridePayload
import com.attan.forge.data.model.PlannedExerciseSlot
import com.attan.forge.data.model.ProgressionAlert
import com.attan.forge.data.model.ProgressionRuleType
import com.attan.forge.data.model.WorkoutDayTemplate
import com.attan.forge.data.seed.WorkoutPlanSeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val Context.forgePrefs by preferencesDataStore(name = "forge_prefs")

data class UserPreferences(
    val planStartDate: String = WorkoutPlanSeed.DEFAULT_START_DATE.toString(),
    val day5OhpFirst: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val autoStartRestTimer: Boolean = true,
    val comebackShields: Int = 2,
    val targetCaloriesKcal: Int = 2200,
    val targetProteinG: Int = 140,
    val targetSteps: Int = 9000,
    val lastExportIso: String = "",
    val lastAgentNote: String = "",
)

data class ResetArchiveInfo(
    val folderName: String,
    val archivedAtMs: Long,
    val expiresAtMs: Long,
    val sessionCount: Int,
    val dailyLogCount: Int,
    val photoCount: Int,
) {
    val daysRemaining: Int
        get() = (((expiresAtMs - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)).toInt() + 1).coerceAtLeast(1)
}

data class ComputedDashboardStats(
    val totalXp: Int,
    val rank: ActiveRank,
    val currentStreakDays: Int,
    val totalWorkoutsCompleted: Int,
    val totalVolumeKg: Float,
    val progressionAlerts: List<ProgressionAlert>,
    val latestElbowScore: Int?,
    val rollingWeightMap: Map<LocalDate, Float?>,
)

class ForgeRepository(private val context: Context) {
    private val db = ForgeDatabase.getInstance(context)
    private val dao = db.forgeDao()
    val exportManager = AgentExportManager(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val PLAN_START = stringPreferencesKey("plan_start_date")
        val DAY5_OHP = booleanPreferencesKey("day5_ohp_first")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
        val AUTO_REST = booleanPreferencesKey("auto_rest_timer")
        val SHIELDS = intPreferencesKey("comeback_shields")
        val TARGET_KCAL = intPreferencesKey("target_kcal")
        val TARGET_PROTEIN = intPreferencesKey("target_protein")
        val TARGET_STEPS = intPreferencesKey("target_steps")
        val LAST_EXPORT = stringPreferencesKey("last_export_iso")
        val LAST_AGENT_NOTE = stringPreferencesKey("last_agent_note")
    }

    private val _lastExportResult = MutableStateFlow<ExportResult?>(null)
    val lastExportResult: StateFlow<ExportResult?> = _lastExportResult.asStateFlow()

    private val _activeArchives = MutableStateFlow<List<ResetArchiveInfo>>(emptyList())
    val activeArchives: StateFlow<List<ResetArchiveInfo>> = _activeArchives.asStateFlow()

    val photosDir: File
        get() = File(context.getExternalFilesDir(null), "progress_photos").apply { mkdirs() }

    private val internalArchiveRoot: File
        get() = File(context.filesDir, "reset_archive").apply { mkdirs() }

    private val externalArchiveRoot: File
        get() = File(context.getExternalFilesDir(null), "agent_export/reset_archive").apply { mkdirs() }

    val preferencesFlow: Flow<UserPreferences> = context.forgePrefs.data.map { p ->
        UserPreferences(
            planStartDate = p[Keys.PLAN_START] ?: WorkoutPlanSeed.DEFAULT_START_DATE.toString(),
            day5OhpFirst = p[Keys.DAY5_OHP] ?: false,
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "AMOLED") }.getOrDefault(ThemeMode.AMOLED),
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            soundEnabled = p[Keys.SOUND] ?: true,
            remindersEnabled = p[Keys.REMINDERS] ?: true,
            autoStartRestTimer = p[Keys.AUTO_REST] ?: true,
            comebackShields = p[Keys.SHIELDS] ?: 2,
            targetCaloriesKcal = p[Keys.TARGET_KCAL] ?: 2200,
            targetProteinG = p[Keys.TARGET_PROTEIN] ?: 140,
            targetSteps = p[Keys.TARGET_STEPS] ?: 9000,
            lastExportIso = p[Keys.LAST_EXPORT] ?: "",
            lastAgentNote = p[Keys.LAST_AGENT_NOTE] ?: "",
        )
    }

    val allSessionsFlow: Flow<List<WorkoutSessionEntity>> = dao.observeAllSessions()
    val activeSessionFlow: Flow<WorkoutSessionEntity?> = dao.observeActiveSession()
    val allSetsFlow: Flow<List<SetLogEntity>> = dao.observeAllSets()
    val allDailyLogsFlow: Flow<List<DailyLogEntity>> = dao.observeAllDailyLogs()
    val allMeasurementsFlow: Flow<List<MeasurementEntity>> = dao.observeAllMeasurements()
    val allPhotosFlow: Flow<List<PhotoEntryEntity>> = dao.observeAllPhotos()
    val achievementsFlow: Flow<List<AchievementEntity>> = dao.observeAchievements()
    val overridesFlow: Flow<List<ExerciseOverrideEntity>> = dao.observeOverrides()

    fun observeSetsForSession(sessionId: Long): Flow<List<SetLogEntity>> =
        dao.observeSetsForSession(sessionId)

    // --- Preference Updates ---
    suspend fun updateTheme(mode: ThemeMode) {
        context.forgePrefs.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDay5OhpFirst(enabled: Boolean) {
        context.forgePrefs.edit { it[Keys.DAY5_OHP] = enabled }
        scheduleAutoExport()
    }

    suspend fun setPlanStartDate(isoDate: String) {
        context.forgePrefs.edit { it[Keys.PLAN_START] = isoDate }
        scheduleAutoExport()
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.forgePrefs.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.forgePrefs.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.forgePrefs.edit { it[Keys.REMINDERS] = enabled }
    }

    suspend fun setAutoRestTimer(enabled: Boolean) {
        context.forgePrefs.edit { it[Keys.AUTO_REST] = enabled }
    }

    suspend fun updateTargets(kcal: Int, protein: Int, steps: Int) {
        context.forgePrefs.edit {
            it[Keys.TARGET_KCAL] = kcal
            it[Keys.TARGET_PROTEIN] = protein
            it[Keys.TARGET_STEPS] = steps
        }
        scheduleAutoExport()
    }

    // --- Starting / Resuming a Live Workout ---
    suspend fun startOrResumeWorkout(dayNumber: Int, date: LocalDate = LocalDate.now()): Long {
        val existing = dao.getActiveSession()
        if (existing != null) return existing.id

        val prefs = preferencesFlow.first()
        val template = WorkoutPlanSeed.buildDays(prefs.day5OhpFirst).first { it.dayNumber == dayNumber }
        val overrides = dao.getAllOverrides().associateBy { it.exerciseId }
        val cardioWeek = WorkoutPlanSeed.cardioForWeek(
            FormatUtils.planWeekNumberForDate(date, FormatUtils.parseDate(prefs.planStartDate))
        )

        val sessionId = dao.insertSession(
            WorkoutSessionEntity(
                date = date.toString(),
                planDayNumber = template.dayNumber,
                planDayTitle = template.title,
                startedAtMs = System.currentTimeMillis(),
                status = "InProgress",
                cardio1Type = if (template.cardio1IsJogProgression) cardioWeek.jogDayTitle else "Incline Walk Zone 2",
            )
        )

        val setsToSeed = mutableListOf<SetLogEntity>()
        for (slot in template.exercises) {
            val guide = WorkoutPlanSeed.EXERCISE_GUIDES[slot.exerciseId]
            val override = overrides[slot.exerciseId]
            val recent = dao.getRecentWorkingSetsForExercise(slot.exerciseId)
            val prefillWeight = override?.customWeightKg
                ?: recent.firstOrNull()?.weightKg
                ?: slot.defaultWeightKg
            val prefillVariation = override?.preferredVariation
                ?: guide?.variations?.firstOrNull()?.label
                ?: ""

            for (i in 1..slot.sets) {
                setsToSeed.add(
                    SetLogEntity(
                        sessionId = sessionId,
                        date = date.toString(),
                        slotKey = slot.slotKey,
                        exerciseId = slot.exerciseId,
                        exerciseName = guide?.name ?: slot.displayTitle,
                        setIndex = i,
                        isWarmup = slot.isWarmupSet,
                        weightKg = prefillWeight,
                        reps = if (slot.isTimedSeconds) null else slot.minReps,
                        durationSec = if (slot.isTimedSeconds) slot.minReps else null,
                        rir = if (guide?.isTendonSensitive == true) 2 else null,
                        completed = false,
                        variation = prefillVariation,
                    )
                )
            }
        }
        dao.insertSets(setsToSeed)
        return sessionId
    }

    suspend fun toggleWarmupCheck(sessionId: Long, itemId: String, totalWarmups: Int) {
        val s = dao.getSessionById(sessionId) ?: return
        val current = s.warmupCheckedKeys.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (!current.add(itemId)) current.remove(itemId)
        dao.updateSession(
            s.copy(
                warmupCheckedKeys = current.joinToString(","),
                warmupCompleted = current.size >= totalWarmups && totalWarmups > 0,
            )
        )
    }

    suspend fun toggleCooldownCheck(sessionId: Long, itemId: String, totalCooldowns: Int) {
        val s = dao.getSessionById(sessionId) ?: return
        val current = s.cooldownCheckedKeys.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (!current.add(itemId)) current.remove(itemId)
        dao.updateSession(
            s.copy(
                cooldownCheckedKeys = current.joinToString(","),
                cooldownCompleted = current.size >= totalCooldowns && totalCooldowns > 0,
            )
        )
    }

    suspend fun updateSet(setLog: SetLogEntity) {
        // Compute PR dynamically if completed working set
        var updated = setLog.copy(updatedAtMs = System.currentTimeMillis())
        if (updated.completed && !updated.isWarmup && (updated.weightKg ?: 0f) > 0f && (updated.reps ?: 0) > 0) {
            val prev = dao.getRecentWorkingSetsForExercise(updated.exerciseId)
                .filter { it.id != updated.id }
            val currentE1rm = FormatUtils.estimate1RM(updated.weightKg ?: 0f, updated.reps ?: 0)
            val prevBestE1rm = prev.maxOfOrNull {
                FormatUtils.estimate1RM(it.weightKg ?: 0f, it.reps ?: 0)
            } ?: 0f
            updated = updated.copy(isPr = prev.isNotEmpty() && currentE1rm > prevBestE1rm + 0.05f)
        } else if (!updated.completed) {
            updated = updated.copy(isPr = false)
        }
        dao.updateSet(updated)
    }

    suspend fun addExtraSet(sessionId: Long, templateSet: SetLogEntity) {
        val existing = dao.getSetsForSession(sessionId).filter { it.slotKey == templateSet.slotKey }
        val nextIndex = (existing.maxOfOrNull { it.setIndex } ?: 0) + 1
        dao.insertSet(
            templateSet.copy(
                id = 0,
                setIndex = nextIndex,
                completed = false,
                isPr = false,
                restActualSec = null,
            )
        )
    }

    suspend fun updateSessionCardio(
        sessionId: Long,
        cardio1Completed: Boolean? = null,
        cardio1Type: String? = null,
        cardio1Minutes: Int? = null,
        cardio1HrOrRpe: String? = null,
        cardio2Completed: Boolean? = null,
        cardio2Minutes: Int? = null,
    ) {
        val s = dao.getSessionById(sessionId) ?: return
        dao.updateSession(
            s.copy(
                cardio1Completed = cardio1Completed ?: s.cardio1Completed,
                cardio1Type = cardio1Type ?: s.cardio1Type,
                cardio1Minutes = cardio1Minutes ?: s.cardio1Minutes,
                cardio1AvgHrOrRpe = cardio1HrOrRpe ?: s.cardio1AvgHrOrRpe,
                cardio2Completed = cardio2Completed ?: s.cardio2Completed,
                cardio2Minutes = cardio2Minutes ?: s.cardio2Minutes,
            )
        )
    }

    suspend fun setVariationForSlot(sessionId: Long, slotKey: String, exerciseId: String, variationLabel: String) {
        val sets = dao.getSetsForSession(sessionId).filter { it.slotKey == slotKey }
        sets.forEach { dao.updateSet(it.copy(variation = variationLabel)) }
        val existing = dao.getAllOverrides().firstOrNull { it.exerciseId == exerciseId }
        dao.upsertOverride(
            ExerciseOverrideEntity(
                exerciseId = exerciseId,
                customWeightKg = existing?.customWeightKg,
                preferredVariation = variationLabel,
                customNote = existing?.customNote,
            )
        )
    }

    suspend fun discardActiveSession(sessionId: Long) {
        dao.deleteSetsForSession(sessionId)
        dao.deleteSession(sessionId)
    }

    data class FinishSummary(
        val session: WorkoutSessionEntity,
        val xpEarned: Int,
        val totalVolumeKg: Float,
        val prCount: Int,
        val completedSets: Int,
        val unlockedAchievements: List<String>,
        val newProgressionAlerts: List<ProgressionAlert>,
    )

    suspend fun finishSession(
        sessionId: Long,
        energyScore: Int?,
        sorenessScore: Int?,
        elbowScore: Int?,
        notes: String,
    ): FinishSummary? {
        val session = dao.getSessionById(sessionId) ?: return null
        val sets = dao.getSetsForSession(sessionId)
        val completedSets = sets.filter { it.completed }
        val totalWorkingSets = sets.count { !it.isWarmup }.coerceAtLeast(1)
        val completedWorking = completedSets.count { !it.isWarmup }
        val status = if (completedWorking >= (totalWorkingSets * 0.7f)) "Y" else "Partial"

        val totalVolume = completedSets.sumOf { set ->
            val wt = set.weightKg ?: 0f
            val r = set.reps ?: 0
            (wt * r).toDouble()
        }.toFloat()
        val prCount = completedSets.count { it.isPr }
        val nowMs = System.currentTimeMillis()
        val durationSec = ((nowMs - session.startedAtMs) / 1000L).toInt().coerceAtLeast(60)

        val xp = 60 +
            (completedSets.size * 12) +
            (if (session.warmupCompleted) 30 else 0) +
            (if (session.cardio1Completed) 45 else 0) +
            (if (session.cardio2Completed) 25 else 0) +
            (if (session.cooldownCompleted) 25 else 0) +
            (prCount * 50)

        val finished = session.copy(
            finishedAtMs = nowMs,
            durationSeconds = durationSec,
            status = status,
            totalVolumeKg = totalVolume,
            prCount = prCount,
            xpEarned = xp,
            energyScore = energyScore,
            sorenessScore = sorenessScore,
            elbowScore = elbowScore,
            notes = notes,
        )
        dao.updateSession(finished)

        // Sync seamlessly into DailyLog row matching the Google Sheet!
        val existingDaily = dao.getDailyLog(session.date)
        val cardioSummary = buildString {
            if (finished.cardio1Completed) append("${finished.cardio1Type} ${finished.cardio1Minutes}m ${finished.cardio1AvgHrOrRpe}".trim())
            if (finished.cardio2Completed) {
                if (isNotEmpty()) append(" + ")
                append("Finisher ${finished.cardio2Minutes}m")
            }
        }
        val keyLiftSummary = completedSets
            .filter { !it.isWarmup }
            .groupBy { it.exerciseId }
            .entries
            .take(4)
            .joinToString("; ") { (exId, list) ->
                val short = WorkoutPlanSeed.EXERCISE_GUIDES[exId]?.shortName ?: exId
                val best = list.maxByOrNull { (it.weightKg ?: 0f) * 10 + (it.reps ?: 0) }
                val wt = best?.weightKg?.let { "${FormatUtils.formatWeight(it)}kg" } ?: "BW"
                val reps = best?.durationSec?.let { "${it}s" } ?: "${best?.reps ?: 0}"
                "$short $wt×$reps"
            }

        dao.upsertDailyLog(
            (existingDaily ?: DailyLogEntity(date = session.date, planDayLabel = session.planDayTitle)).copy(
                planDayLabel = session.planDayTitle,
                workoutDone = status,
                cardioDoneSummary = cardioSummary.ifBlank { existingDaily?.cardioDoneSummary ?: "" },
                keyLiftsNotes = keyLiftSummary.ifBlank { existingDaily?.keyLiftsNotes ?: "" },
                energyScore = energyScore ?: existingDaily?.energyScore,
                sorenessScore = sorenessScore ?: existingDaily?.sorenessScore,
                elbowScore = elbowScore ?: existingDaily?.elbowScore,
                freeNotes = if (notes.isNotBlank()) notes else (existingDaily?.freeNotes ?: ""),
                updatedAtMs = nowMs,
            )
        )

        val newlyUnlocked = evaluateAchievements()
        val alerts = computeProgressionAlerts()
        scheduleAutoExport()

        return FinishSummary(
            session = finished,
            xpEarned = xp,
            totalVolumeKg = totalVolume,
            prCount = prCount,
            completedSets = completedSets.size,
            unlockedAchievements = newlyUnlocked,
            newProgressionAlerts = alerts,
        )
    }

    // --- Daily Log & Measurements ---
    suspend fun saveDailyLog(log: DailyLogEntity) {
        dao.upsertDailyLog(log.copy(updatedAtMs = System.currentTimeMillis()))
        evaluateAchievements()
        scheduleAutoExport()
    }

    suspend fun saveMeasurement(measurement: MeasurementEntity) {
        dao.upsertMeasurement(measurement.copy(updatedAtMs = System.currentTimeMillis()))
        evaluateAchievements()
        scheduleAutoExport()
    }

    suspend fun savePhotoEntry(date: String, poseId: String, poseName: String, subShot: String, filePath: String) {
        val file = File(filePath)
        dao.insertPhoto(
            PhotoEntryEntity(
                date = date,
                poseId = poseId,
                poseName = poseName,
                subShot = subShot,
                filePath = filePath,
                relativeFileName = file.name,
            )
        )
        val existingDaily = dao.getDailyLog(date)
        val countToday = dao.getAllPhotosAsc().count { it.date == date }
        val prefs = preferencesFlow.first()
        val planDayLabel = dayLabelForDate(FormatUtils.parseDate(date), prefs)
        dao.upsertDailyLog(
            (existingDaily ?: DailyLogEntity(date = date, planDayLabel = planDayLabel)).copy(
                photoCheckIn = "Logged ($countToday shots)",
                updatedAtMs = System.currentTimeMillis(),
            )
        )
        evaluateAchievements()
        scheduleAutoExport()
    }

    suspend fun deletePhoto(id: Long) {
        val target = dao.getAllPhotosAsc().firstOrNull { it.id == id }
        target?.let { runCatching { File(it.filePath).delete() } }
        dao.deletePhoto(id)
        scheduleAutoExport()
    }

    suspend fun saveExerciseOverride(exerciseId: String, weightKg: Float?, variation: String?, note: String?) {
        dao.upsertOverride(
            ExerciseOverrideEntity(
                exerciseId = exerciseId,
                customWeightKg = weightKg,
                preferredVariation = variation,
                customNote = note,
            )
        )
        scheduleAutoExport()
    }

    suspend fun importAgentPlanOverride(jsonText: String): Result<String> = runCatching {
        val payload = json.decodeFromString<PlanOverridePayload>(jsonText)
        context.forgePrefs.edit { prefs ->
            payload.day5OhpFirst?.let { prefs[Keys.DAY5_OHP] = it }
            payload.targetCaloriesKcal?.let { prefs[Keys.TARGET_KCAL] = it }
            payload.targetProteinG?.let { prefs[Keys.TARGET_PROTEIN] = it }
            payload.targetSteps?.let { prefs[Keys.TARGET_STEPS] = it }
            if (payload.noteFromAgent.isNotBlank()) prefs[Keys.LAST_AGENT_NOTE] = payload.noteFromAgent
        }
        for (update in payload.exerciseUpdates) {
            dao.upsertOverride(
                ExerciseOverrideEntity(
                    exerciseId = update.exerciseId,
                    customWeightKg = update.customWeightKg,
                    preferredVariation = update.preferredVariation,
                    customNote = update.customNote,
                )
            )
        }
        scheduleAutoExport()
        "Applied ${payload.exerciseUpdates.size} exercise updates" +
            if (payload.noteFromAgent.isNotBlank()) ": ${payload.noteFromAgent}" else ""
    }

    // --- Analytics & Gamification ---
    suspend fun computeDashboardStats(
        sessions: List<WorkoutSessionEntity>,
        logs: List<DailyLogEntity>,
        measurements: List<MeasurementEntity>,
        photos: List<PhotoEntryEntity>,
        achievements: List<AchievementEntity>,
    ): ComputedDashboardStats {
        val completedSessions = sessions.filter { it.status == "Y" || it.status == "Partial" }
        val logXp = logs.count { it.morningWeightKg != null } * 15 +
            logs.count { it.caloriesKcal != null || it.proteinG != null } * 15
        val measXp = measurements.size * 40
        val photoXp = photos.size * 15
        val achXp = achievements.sumOf { it.xpGranted }
        val totalXp = completedSessions.sumOf { it.xpEarned } + logXp + measXp + photoXp + achXp

        val rank = rankForXp(totalXp)
        val streak = computeStreak(logs, completedSessions)
        val alerts = computeProgressionAlerts()
        val latestElbow = logs.filter { it.elbowScore != null }.maxByOrNull { it.date }?.elbowScore
            ?: completedSessions.filter { it.elbowScore != null }.maxByOrNull { it.date }?.elbowScore
        val rollingMap = FormatUtils.rolling7DayAverage(
            logs.map { FormatUtils.parseDate(it.date) to it.morningWeightKg }
        )
        return ComputedDashboardStats(
            totalXp = totalXp,
            rank = rank,
            currentStreakDays = streak,
            totalWorkoutsCompleted = completedSessions.size,
            totalVolumeKg = completedSessions.sumOf { it.totalVolumeKg.toDouble() }.toFloat(),
            progressionAlerts = alerts,
            latestElbowScore = latestElbow,
            rollingWeightMap = rollingMap,
        )
    }

    private fun rankForXp(xp: Int): ActiveRank {
        val tiers = WorkoutPlanSeed.RANK_TIERS
        var idx = 0
        for (i in tiers.indices) {
            if (xp >= tiers[i].first) idx = i
        }
        val level = idx + 1
        val start = tiers[idx].first
        val next = tiers.getOrNull(idx + 1)?.first ?: (start + 4000)
        return ActiveRank(level, tiers[idx].second, xp, start, next)
    }

    private fun computeStreak(logs: List<DailyLogEntity>, sessions: List<WorkoutSessionEntity>): Int {
        val activeDates = buildSet {
            logs.forEach {
                if (it.workoutDone in setOf("Y", "Partial", "Rest") || it.morningWeightKg != null) {
                    add(FormatUtils.parseDate(it.date))
                }
            }
            sessions.forEach { add(FormatUtils.parseDate(it.date)) }
        }
        if (activeDates.isEmpty()) return 0
        var cursor = LocalDate.now()
        if (cursor !in activeDates && cursor.minusDays(1) in activeDates) {
            cursor = cursor.minusDays(1)
        }
        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    suspend fun computeProgressionAlerts(): List<ProgressionAlert> {
        val prefs = preferencesFlow.first()
        val days = WorkoutPlanSeed.buildDays(prefs.day5OhpFirst)
        val overrides = dao.getAllOverrides().associateBy { it.exerciseId }
        val alerts = mutableListOf<ProgressionAlert>()
        val seenExercises = mutableSetOf<String>()

        for (day in days) {
            for (slot in day.exercises) {
                if (slot.isWarmupSet || slot.progressionType == ProgressionRuleType.WARMUP_ONLY) continue
                if (!seenExercises.add(slot.exerciseId)) continue
                val recentSets = dao.getRecentWorkingSetsForExercise(slot.exerciseId)
                if (recentSets.isEmpty()) continue
                val latestSessionId = recentSets.first().sessionId
                val lastSessionSets = recentSets.filter { it.sessionId == latestSessionId }
                if (lastSessionSets.size < slot.sets) continue

                val allHitTop = if (slot.isTimedSeconds) {
                    lastSessionSets.take(slot.sets).all { (it.durationSec ?: 0) >= slot.maxReps }
                } else {
                    lastSessionSets.take(slot.sets).all { (it.reps ?: 0) >= slot.maxReps }
                }
                val baseWeight = overrides[slot.exerciseId]?.customWeightKg
                    ?: lastSessionSets.firstOrNull()?.weightKg
                    ?: slot.defaultWeightKg
                    ?: 0f
                if (allHitTop && slot.weightIncrementKg > 0f) {
                    val suggested = baseWeight + slot.weightIncrementKg
                    val summary = lastSessionSets.take(slot.sets).joinToString("/") {
                        if (slot.isTimedSeconds) "${it.durationSec ?: 0}s" else "${it.reps ?: 0}"
                    }
                    alerts.add(
                        ProgressionAlert(
                            exerciseId = slot.exerciseId,
                            exerciseName = WorkoutPlanSeed.EXERCISE_GUIDES[slot.exerciseId]?.name ?: slot.displayTitle,
                            currentWeightKg = baseWeight,
                            suggestedWeightKg = suggested,
                            reason = "All ${slot.sets} sets hit ${slot.maxReps}${if (slot.isTimedSeconds) "s" else " reps"}!",
                            lastSetSummary = "${FormatUtils.formatWeight(baseWeight)}kg · $summary",
                        )
                    )
                }
            }
        }
        return alerts
    }

    private suspend fun evaluateAchievements(): List<String> {
        val sessions = dao.getAllSessions().filter { it.status == "Y" || it.status == "Partial" }
        val logs = dao.getAllDailyLogsAsc()
        val measurements = dao.getAllMeasurementsAsc()
        val photos = dao.getAllPhotosAsc()
        val sets = dao.getAllSets().filter { it.completed && !it.isWarmup }
        val unlockedNow = mutableListOf<String>()

        suspend fun grant(id: String) {
            val spec = WorkoutPlanSeed.ACHIEVEMENTS.firstOrNull { it.id == id } ?: return
            val rowId = dao.insertAchievement(AchievementEntity(id, System.currentTimeMillis(), spec.xpReward))
            if (rowId != -1L) unlockedNow.add(spec.title)
        }

        if (sessions.isNotEmpty()) grant("first_workout")
        if (sessions.any { it.warmupCompleted && it.cardio1Completed && it.cooldownCompleted }) grant("full_stack")
        if (sets.any { it.exerciseId == "deadlift" && (it.weightKg ?: 0f) >= 60f }) grant("deadlift_60")
        val forearmSessionIds = sets.filter { it.exerciseId in setOf("wrist_curl", "strap_pronation", "reverse_ez_curl") }.map { it.sessionId }.toSet()
        if (forearmSessionIds.size >= 3) grant("iron_forearms")
        if (computeProgressionAlerts().isNotEmpty()) grant("level_up_lift")
        if (photos.isNotEmpty()) grant("first_photos")
        if (measurements.isNotEmpty()) grant("first_measure")
        if (logs.count { it.morningWeightKg != null } >= 7) grant("data_streak_7")
        if (sessions.size >= 12) grant("consistency_12")
        if (sessions.size >= 24) grant("consistency_24")
        return unlockedNow
    }

    // --- Export Snapshot Building ---
    suspend fun buildAgentSnapshot(): AgentExportSnapshot {
        val prefs = preferencesFlow.first()
        val startDate = FormatUtils.parseDate(prefs.planStartDate)
        val today = LocalDate.now()
        val currentWeek = FormatUtils.planWeekNumberForDate(today, startDate)
        val cardioWeek = WorkoutPlanSeed.cardioForWeek(currentWeek)
        val sessions = dao.getAllSessions()
        val allSets = dao.getAllSets().groupBy { it.sessionId }
        val existingLogs = dao.getAllDailyLogsAsc().associateBy { it.date }
        val measurements = dao.getAllMeasurementsAsc()
        val photos = dao.getAllPhotosAsc()
        val overrides = dao.getAllOverrides()
        val achievements = dao.getAllAchievements()

        // Merge baseline 28-day plan dates + any logged dates past day 28
        val allDates = sortedSetOf<LocalDate>()
        for (i in 0 until 28) allDates.add(startDate.plusDays(i.toLong()))
        existingLogs.keys.forEach { allDates.add(FormatUtils.parseDate(it)) }
        sessions.forEach { allDates.add(FormatUtils.parseDate(it.date)) }
        if (!today.isBefore(startDate)) allDates.add(today)

        val dateToWeight = allDates.map { it to existingLogs[it.toString()]?.morningWeightKg }
        val rollingMap = FormatUtils.rolling7DayAverage(dateToWeight)

        val agentDailyLogs = allDates.map { date ->
            val key = date.toString()
            val row = existingLogs[key]
            val planDayNum = FormatUtils.planDayNumberForDate(date, startDate)
            val planTemplate = WorkoutPlanSeed.buildDays(prefs.day5OhpFirst).first { it.dayNumber == planDayNum }
            val photoDue = if (FormatUtils.isPhotoDueDate(date, startDate)) "Photo Due (6 Poses)" else ""
            AgentDailyLog(
                date = key,
                weekday = FormatUtils.dayAbbr(key),
                planDayLabel = row?.planDayLabel?.ifBlank { planTemplate.title } ?: planTemplate.title,
                morningWeightKg = row?.morningWeightKg,
                rolling7DayAvgKg = rollingMap[date],
                sleepHrs = row?.sleepHrs,
                caloriesKcal = row?.caloriesKcal,
                proteinG = row?.proteinG,
                steps = row?.steps,
                workoutDone = row?.workoutDone ?: "",
                cardioDoneSummary = row?.cardioDoneSummary ?: "",
                keyLiftsNotes = row?.keyLiftsNotes ?: "",
                energyScore = row?.energyScore,
                sorenessScore = row?.sorenessScore,
                elbowScore = row?.elbowScore,
                photoCheckIn = row?.photoCheckIn?.ifBlank { photoDue } ?: photoDue,
                dailyTriggers = row?.dailyTriggersCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
                freeNotes = row?.freeNotes ?: "",
            )
        }

        val loggedWeights = agentDailyLogs.mapNotNull { it.morningWeightKg }
        val startWt = loggedWeights.firstOrNull()
        val latestWt = loggedWeights.lastOrNull()
        val latest7d = agentDailyLogs.mapNotNull { it.rolling7DayAvgKg }.lastOrNull()
        val wtDelta = if (startWt != null && latestWt != null && loggedWeights.size >= 2) latestWt - startWt else null

        val baselineMeas = measurements.firstOrNull()
        val latestMeas = measurements.lastOrNull()
        val waistDelta = if (baselineMeas?.waistCm != null && latestMeas?.waistCm != null && measurements.size >= 2) {
            latestMeas.waistCm - baselineMeas.waistCm
        } else null
        fun avgPair(r: Float?, l: Float?): Float? {
            val list = listOfNotNull(r, l)
            return if (list.isEmpty()) null else list.average().toFloat()
        }
        val armBase = baselineMeas?.let { avgPair(it.upperArmRightCm, it.upperArmLeftCm) }
        val armLate = latestMeas?.let { avgPair(it.upperArmRightCm, it.upperArmLeftCm) }
        val armDelta = if (armBase != null && armLate != null && measurements.size >= 2) armLate - armBase else null

        val foreBase = baselineMeas?.let { avgPair(it.forearmRightCm, it.forearmLeftCm) }
        val foreLate = latestMeas?.let { avgPair(it.forearmRightCm, it.forearmLeftCm) }
        val foreDelta = if (foreBase != null && foreLate != null && measurements.size >= 2) foreLate - foreBase else null

        val dashStats = computeDashboardStats(sessions, existingLogs.values.toList(), measurements, photos, achievements)
        val elbowFlag = when {
            dashStats.latestElbowScore == null -> "No data yet"
            dashStats.latestElbowScore <= 4 -> "HIGH CAUTION (${dashStats.latestElbowScore}/10) — Deload forearm isolation"
            dashStats.latestElbowScore <= 6 -> "MODERATE CAUTION (${dashStats.latestElbowScore}/10) — Keep 2–3 RIR"
            else -> "HEALTHY (${dashStats.latestElbowScore}/10)"
        }

        val nowIso = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
        val agentSessions = sessions.map { s ->
            AgentWorkoutSession(
                sessionId = s.id,
                date = s.date,
                planDayNumber = s.planDayNumber,
                planDayTitle = s.planDayTitle,
                startedAtMs = s.startedAtMs,
                finishedAtMs = s.finishedAtMs,
                durationMinutes = (s.durationSeconds / 60).coerceAtLeast(if (s.finishedAtMs != null) 1 else 0),
                status = s.status,
                warmupCompleted = s.warmupCompleted,
                cardio1Completed = s.cardio1Completed,
                cardio1Type = s.cardio1Type,
                cardio1Minutes = s.cardio1Minutes,
                cardio1AvgHrOrRpe = s.cardio1AvgHrOrRpe,
                cardio2Completed = s.cardio2Completed,
                cardio2Minutes = s.cardio2Minutes,
                cooldownCompleted = s.cooldownCompleted,
                totalVolumeKg = s.totalVolumeKg,
                prCount = s.prCount,
                xpEarned = s.xpEarned,
                energyScore = s.energyScore,
                sorenessScore = s.sorenessScore,
                elbowScore = s.elbowScore,
                notes = s.notes,
                sets = (allSets[s.id] ?: emptyList()).map { st ->
                    AgentSetLog(
                        slotKey = st.slotKey,
                        exerciseId = st.exerciseId,
                        exerciseName = st.exerciseName,
                        setIndex = st.setIndex,
                        setType = if (st.isWarmup) "WARMUP" else "WORKING",
                        weightKg = st.weightKg,
                        reps = st.reps,
                        durationSec = st.durationSec,
                        rir = st.rir,
                        completed = st.completed,
                        isPr = st.isPr,
                        variation = st.variation,
                        restActualSec = st.restActualSec,
                        note = st.note,
                    )
                },
            )
        }

        return AgentExportSnapshot(
            exportedAtIso = nowIso,
            plan = AgentPlanSummary(
                planStartDate = prefs.planStartDate,
                currentWeekNumber = currentWeek,
                currentCardioPhase = "${cardioWeek.weekRangeLabel}: ${cardioWeek.jogDayDescription}",
                day5OhpFirst = prefs.day5OhpFirst,
                targetCaloriesKcal = prefs.targetCaloriesKcal,
                targetProteinG = prefs.targetProteinG,
                targetSteps = prefs.targetSteps,
                splitSchedule = WorkoutPlanSeed.buildDays(prefs.day5OhpFirst).map { "${it.weekdayDefault}: ${it.title}" },
            ),
            profileAndGamification = AgentGamificationSummary(
                totalXp = dashStats.totalXp,
                level = dashStats.rank.level,
                rankTitle = dashStats.rank.title,
                currentStreakDays = dashStats.currentStreakDays,
                comebackShieldsLeft = prefs.comebackShields,
                totalWorkoutsCompleted = dashStats.totalWorkoutsCompleted,
                totalVolumeKg = dashStats.totalVolumeKg,
            ),
            kpis = AgentKpiSummary(
                trackingPeriodStart = prefs.planStartDate,
                startingWeightKg = startWt,
                latestWeightKg = latestWt,
                latest7DayAvgWeightKg = latest7d,
                totalWeightChangeKg = wtDelta,
                waistChangeCm = waistDelta,
                upperArmAvgChangeCm = armDelta,
                forearmAvgChangeCm = foreDelta,
                avgDailyCalories = agentDailyLogs.mapNotNull { it.caloriesKcal }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                avgDailyProteinG = agentDailyLogs.mapNotNull { it.proteinG }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                avgSleepHrs = agentDailyLogs.mapNotNull { it.sleepHrs }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                avgDailySteps = agentDailyLogs.mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                avgEnergy = agentDailyLogs.mapNotNull { it.energyScore }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                avgSoreness = agentDailyLogs.mapNotNull { it.sorenessScore }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                avgElbowScore = agentDailyLogs.mapNotNull { it.elbowScore }.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                workoutsCompletedCount = agentDailyLogs.count { it.workoutDone == "Y" },
                workoutsPartialCount = agentDailyLogs.count { it.workoutDone == "Partial" },
                daysMissedCount = agentDailyLogs.count { it.workoutDone == "Missed" },
            ),
            progressionAlerts = dashStats.progressionAlerts,
            elbowHealthFlag = elbowFlag,
            workoutSessions = agentSessions,
            dailyLogs = agentDailyLogs,
            weeklyMeasurements = measurements.map { m ->
                AgentMeasurement(
                    date = m.date,
                    milestone = m.milestone,
                    waistCm = m.waistCm,
                    upperArmRightCm = m.upperArmRightCm,
                    upperArmLeftCm = m.upperArmLeftCm,
                    forearmRightCm = m.forearmRightCm,
                    forearmLeftCm = m.forearmLeftCm,
                    chestCm = m.chestCm,
                    thighRightCm = m.thighRightCm,
                    notes = m.notes,
                )
            },
            progressPhotos = photos.map { p ->
                AgentPhotoMetadata(p.id, p.date, p.poseId, p.poseName, p.subShot, p.relativeFileName)
            },
            activeOverrides = overrides.map { o ->
                AgentExerciseOverride(o.exerciseId, o.customWeightKg, o.preferredVariation, o.customNote)
            },
            achievementsUnlocked = achievements.map { it.id },
            worldRadioRatings = WorldRadioManager.readRatingsSnapshot(context).map { r ->
                AgentWorldRadioRating(r.cc, r.country, r.stationName, r.date, r.rating, r.note)
            },
        )
    }

    suspend fun runManualExport(): ExportResult {
        val snapshot = buildAgentSnapshot()
        val result = exportManager.exportSnapshot(snapshot)
        _lastExportResult.value = result
        if (result.success) {
            context.forgePrefs.edit { it[Keys.LAST_EXPORT] = result.exportedAtIso }
        }
        return result
    }

    fun scheduleAutoExport() {
        scope.launch {
            runCatching { runManualExport() }
        }
    }

    /**
     * Soft-reset: archives ALL logs + photos inside app-private storage (and app-external agent mirror)
     * for 7 days before permanent removal. Automatically deleted immediately if the app is uninstalled!
     */
    suspend fun clearAllUserData(): ResetArchiveInfo? {
        val archiveInfo = createResetArchive()
        dao.clearSets()
        dao.clearSessions()
        dao.clearDailyLogs()
        dao.clearMeasurements()
        dao.clearPhotos()
        dao.clearAchievements()
        dao.clearOverrides()
        // Move/clear active photosDir (copies already safely archived inside reset_archive for 7 days!)
        photosDir.listFiles()?.forEach { it.delete() }
        File(context.filesDir, "progress_photos").deleteRecursively()
        refreshArchiveList()
        scheduleAutoExport()
        return archiveInfo
    }

    private suspend fun createResetArchive(): ResetArchiveInfo? = runCatching {
        val sessions = dao.getAllSessions()
        val sets = dao.getAllSets()
        val logs = dao.getAllDailyLogsAsc()
        val meas = dao.getAllMeasurementsAsc()
        val photos = dao.getAllPhotosAsc()
        val overrides = dao.getAllOverrides()
        val achievements = dao.getAllAchievements()
        if (sessions.isEmpty() && logs.isEmpty() && meas.isEmpty() && photos.isEmpty()) return null

        val now = System.currentTimeMillis()
        val expires = now + 7L * 24L * 60L * 60L * 1000L
        val folderName = "archive_$now"
        val destInt = File(internalArchiveRoot, folderName).apply { mkdirs() }
        val destExt = File(externalArchiveRoot, folderName).apply { mkdirs() }

        val snapshotJson = Json { prettyPrint = true; encodeDefaults = true }
            .encodeToString(AgentExportSnapshot.serializer(), buildAgentSnapshot())
        File(destInt, "forge_state.json").writeText(snapshotJson)
        File(destExt, "forge_state.json").writeText(snapshotJson)

        val metaJson = """{"archivedAtMs":$now,"expiresAtMs":$expires,"sessionCount":${sessions.size},"dailyLogCount":${logs.size},"photoCount":${photos.size}}"""
        File(destInt, "meta.json").writeText(metaJson)
        File(destExt, "meta.json").writeText(metaJson)

        // Archive photos (app-private only so uninstall ALWAYS deletes them cleanly)
        val archPhotosInt = File(destInt, "photos").apply { mkdirs() }
        photos.forEach { p ->
            val src = File(p.filePath)
            if (src.exists()) {
                runCatching { src.copyTo(File(archPhotosInt, src.name), overwrite = true) }
            }
        }
        // Keep raw serialized Room tables for lossless in-app restore
        val rawPayload = buildString {
            appendLine("#FORGE_META#$now#$expires")
            for (d in logs) {
                appendLine("DL|${d.date}|${d.planDayLabel}|${d.morningWeightKg ?: ""}|${d.sleepHrs ?: ""}|${d.caloriesKcal ?: ""}|${d.proteinG ?: ""}|${d.steps ?: ""}|${d.workoutDone}|${d.cardioDoneSummary.replace("|","/")}|${d.keyLiftsNotes.replace("|","/")}|${d.energyScore ?: ""}|${d.sorenessScore ?: ""}|${d.elbowScore ?: ""}|${d.photoCheckIn.replace("|","/")}|${d.dailyTriggersCsv.replace("|",";")}|${d.freeNotes.replace("|","/").replace("\n"," ")}")
            }
            for (m in meas) {
                appendLine("MS|${m.date}|${m.milestone}|${m.waistCm ?: ""}|${m.upperArmRightCm ?: ""}|${m.upperArmLeftCm ?: ""}|${m.forearmRightCm ?: ""}|${m.forearmLeftCm ?: ""}|${m.chestCm ?: ""}|${m.thighRightCm ?: ""}|${m.notes.replace("|","/")}")
            }
        }
        File(destInt, "restore_dump.txt").writeText(rawPayload)
        ResetArchiveInfo(folderName, now, expires, sessions.size, logs.size, photos.size)
    }.getOrNull()

    fun purgeExpiredArchivesAsync() {
        scope.launch {
            val now = System.currentTimeMillis()
            listOf(internalArchiveRoot, externalArchiveRoot).forEach { root ->
                root.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
                    val ts = dir.name.removePrefix("archive_").toLongOrNull() ?: 0L
                    if (now - ts > 7L * 24L * 60L * 60L * 1000L) {
                        dir.deleteRecursively()
                    }
                }
            }
            refreshArchiveList()
        }
    }

    private fun refreshArchiveList() {
        val now = System.currentTimeMillis()
        val list = internalArchiveRoot.listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("archive_") }
            ?.mapNotNull { dir ->
                val ts = dir.name.removePrefix("archive_").toLongOrNull() ?: return@mapNotNull null
                val exp = ts + 7L * 24L * 60L * 60L * 1000L
                if (now > exp) return@mapNotNull null
                val meta = runCatching { File(dir, "meta.json").readText() }.getOrDefault("")
                fun intField(k: String) = Regex("\"$k\":(\\d+)").find(meta)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                ResetArchiveInfo(dir.name, ts, exp, intField("sessionCount"), intField("dailyLogCount"), intField("photoCount"))
            }
            ?.sortedByDescending { it.archivedAtMs }
            ?: emptyList()
        _activeArchives.value = list
    }

    suspend fun restoreLatestArchive(): Result<String> = runCatching {
        val latest = _activeArchives.value.firstOrNull() ?: error("No 7-day archive available")
        val dir = File(internalArchiveRoot, latest.folderName)
        val snapFile = File(dir, "forge_state.json")
        if (snapFile.exists()) {
            val snap = json.decodeFromString<AgentExportSnapshot>(snapFile.readText())
            for (d in snap.dailyLogs) {
                if (d.morningWeightKg != null || d.caloriesKcal != null || d.proteinG != null || d.workoutDone.isNotBlank() || d.freeNotes.isNotBlank()) {
                    dao.upsertDailyLog(
                        DailyLogEntity(
                            date = d.date, planDayLabel = d.planDayLabel,
                            morningWeightKg = d.morningWeightKg, sleepHrs = d.sleepHrs,
                            caloriesKcal = d.caloriesKcal, proteinG = d.proteinG, steps = d.steps,
                            workoutDone = d.workoutDone, cardioDoneSummary = d.cardioDoneSummary,
                            keyLiftsNotes = d.keyLiftsNotes, energyScore = d.energyScore,
                            sorenessScore = d.sorenessScore, elbowScore = d.elbowScore,
                            photoCheckIn = d.photoCheckIn, dailyTriggersCsv = d.dailyTriggers.joinToString(","),
                            freeNotes = d.freeNotes,
                        )
                    )
                }
            }
            for (m in snap.weeklyMeasurements) {
                dao.upsertMeasurement(
                    MeasurementEntity(
                        date = m.date, milestone = m.milestone, waistCm = m.waistCm,
                        upperArmRightCm = m.upperArmRightCm, upperArmLeftCm = m.upperArmLeftCm,
                        forearmRightCm = m.forearmRightCm, forearmLeftCm = m.forearmLeftCm,
                        chestCm = m.chestCm, thighRightCm = m.thighRightCm, notes = m.notes,
                    )
                )
            }
            for (s in snap.workoutSessions) {
                val sid = dao.insertSession(
                    WorkoutSessionEntity(
                        date = s.date, planDayNumber = s.planDayNumber, planDayTitle = s.planDayTitle,
                        startedAtMs = s.startedAtMs, finishedAtMs = s.finishedAtMs,
                        durationSeconds = s.durationMinutes * 60, status = s.status,
                        warmupCompleted = s.warmupCompleted, cardio1Completed = s.cardio1Completed,
                        cardio1Type = s.cardio1Type, cardio1Minutes = s.cardio1Minutes,
                        cardio1AvgHrOrRpe = s.cardio1AvgHrOrRpe, cardio2Completed = s.cardio2Completed,
                        cardio2Minutes = s.cardio2Minutes, cooldownCompleted = s.cooldownCompleted,
                        totalVolumeKg = s.totalVolumeKg, prCount = s.prCount, xpEarned = s.xpEarned,
                        energyScore = s.energyScore, sorenessScore = s.sorenessScore,
                        elbowScore = s.elbowScore, notes = s.notes,
                    )
                )
                dao.insertSets(s.sets.map { st ->
                    SetLogEntity(
                        sessionId = sid, date = s.date, slotKey = st.slotKey,
                        exerciseId = st.exerciseId, exerciseName = st.exerciseName,
                        setIndex = st.setIndex, isWarmup = st.setType == "WARMUP",
                        weightKg = st.weightKg, reps = st.reps, durationSec = st.durationSec,
                        rir = st.rir, completed = st.completed, isPr = st.isPr,
                        variation = st.variation, restActualSec = st.restActualSec, note = st.note,
                    )
                })
            }
            val archPhotos = File(dir, "photos")
            for (pm in snap.progressPhotos) {
                val src = File(archPhotos, pm.relativeFileName)
                if (src.exists()) {
                    val dst = File(photosDir, src.name)
                    src.copyTo(dst, overwrite = true)
                    dao.insertPhoto(
                        PhotoEntryEntity(
                            date = pm.date, poseId = pm.poseId, poseName = pm.poseName,
                            subShot = pm.subShot, filePath = dst.absolutePath, relativeFileName = dst.name,
                        )
                    )
                }
            }
        }
        dir.deleteRecursively()
        File(externalArchiveRoot, latest.folderName).deleteRecursively()
        refreshArchiveList()
        scheduleAutoExport()
        "Restored ${latest.dailyLogCount} daily logs, ${latest.sessionCount} workouts & ${latest.photoCount} photos!"
    }

    private fun dayLabelForDate(date: LocalDate, prefs: UserPreferences): String {
        val num = FormatUtils.planDayNumberForDate(date, FormatUtils.parseDate(prefs.planStartDate))
        return WorkoutPlanSeed.buildDays(prefs.day5OhpFirst).first { it.dayNumber == num }.title
    }

    fun dayTemplate(dayNumber: Int, day5OhpFirst: Boolean): WorkoutDayTemplate =
        WorkoutPlanSeed.buildDays(day5OhpFirst).first { it.dayNumber == dayNumber }
}
