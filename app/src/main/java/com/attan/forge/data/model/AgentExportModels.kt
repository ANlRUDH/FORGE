package com.attan.forge.data.model

import kotlinx.serialization.Serializable

/**
 * Versioned, deterministic JSON schema written to /sdcard/Documents/ForgeWorkout/forge_state.json
 * so AI agents (Antigravity, Claude Code, Codex, Gemini, ChatGPT) can parse everything cleanly.
 */
@Serializable
data class AgentExportSnapshot(
    val schemaVersion: String = "1.0",
    val appName: String = "FORGE",
    val exportedAtIso: String,
    val agentInstructions: String = AGENT_INSTRUCTIONS_TEXT,
    val plan: AgentPlanSummary,
    val profileAndGamification: AgentGamificationSummary,
    val kpis: AgentKpiSummary,
    val progressionAlerts: List<ProgressionAlert>,
    val elbowHealthFlag: String,
    val workoutSessions: List<AgentWorkoutSession>,
    val dailyLogs: List<AgentDailyLog>,
    val weeklyMeasurements: List<AgentMeasurement>,
    val progressPhotos: List<AgentPhotoMetadata>,
    val activeOverrides: List<AgentExerciseOverride>,
    val achievementsUnlocked: List<String>,
    val worldRadioRatings: List<AgentWorldRadioRating> = emptyList(),
) {
    companion object {
        const val AGENT_INSTRUCTIONS_TEXT =
            "Read-only snapshot of Attan's gym & body recomposition tracker. Units: weight=kg, body=cm, sleep=hrs, scores=1..10 (10=best/pain-free). " +
                "workoutDone uses Google Sheet enum: Y | Partial | Rest | Missed. Elbow score <=5 activates tendon-caution mode on forearm/arm-wrestling moves. " +
                "To suggest plan weight/rep updates, write a forge_plan_override.json matching PlanOverridePayload."
    }
}

@Serializable
data class AgentPlanSummary(
    val planStartDate: String,
    val currentWeekNumber: Int,
    val currentCardioPhase: String,
    val day5OhpFirst: Boolean,
    val targetCaloriesKcal: Int?,
    val targetProteinG: Int?,
    val targetSteps: Int?,
    val splitSchedule: List<String>,
)

@Serializable
data class AgentGamificationSummary(
    val totalXp: Int,
    val level: Int,
    val rankTitle: String,
    val currentStreakDays: Int,
    val comebackShieldsLeft: Int,
    val totalWorkoutsCompleted: Int,
    val totalVolumeKg: Float,
)

@Serializable
data class AgentKpiSummary(
    val trackingPeriodStart: String,
    val startingWeightKg: Float?,
    val latestWeightKg: Float?,
    val latest7DayAvgWeightKg: Float?,
    val totalWeightChangeKg: Float?,
    val waistChangeCm: Float?,
    val upperArmAvgChangeCm: Float?,
    val forearmAvgChangeCm: Float?,
    val avgDailyCalories: Float?,
    val avgDailyProteinG: Float?,
    val avgSleepHrs: Float?,
    val avgDailySteps: Float?,
    val avgEnergy: Float?,
    val avgSoreness: Float?,
    val avgElbowScore: Float?,
    val workoutsCompletedCount: Int,
    val workoutsPartialCount: Int,
    val daysMissedCount: Int,
)

@Serializable
data class AgentWorkoutSession(
    val sessionId: Long,
    val date: String,
    val planDayNumber: Int,
    val planDayTitle: String,
    val startedAtMs: Long,
    val finishedAtMs: Long?,
    val durationMinutes: Int,
    val status: String, // "Y", "Partial", "InProgress"
    val warmupCompleted: Boolean,
    val cardio1Completed: Boolean,
    val cardio1Type: String,
    val cardio1Minutes: Int,
    val cardio1AvgHrOrRpe: String,
    val cardio2Completed: Boolean,
    val cardio2Minutes: Int,
    val cooldownCompleted: Boolean,
    val totalVolumeKg: Float,
    val prCount: Int,
    val xpEarned: Int,
    val energyScore: Int?,
    val sorenessScore: Int?,
    val elbowScore: Int?,
    val notes: String,
    val sets: List<AgentSetLog>,
)

@Serializable
data class AgentSetLog(
    val slotKey: String,
    val exerciseId: String,
    val exerciseName: String,
    val setIndex: Int,
    val setType: String, // "WARMUP" | "WORKING"
    val weightKg: Float?,
    val reps: Int?,
    val durationSec: Int?,
    val rir: Int?,
    val completed: Boolean,
    val isPr: Boolean,
    val variation: String,
    val restActualSec: Int?,
    val note: String,
)

@Serializable
data class AgentDailyLog(
    val date: String,
    val weekday: String,
    val planDayLabel: String,
    val morningWeightKg: Float?,
    val rolling7DayAvgKg: Float?,
    val sleepHrs: Float?,
    val caloriesKcal: Int?,
    val proteinG: Int?,
    val steps: Int?,
    val workoutDone: String, // "Y" | "Partial" | "Rest" | "Missed" | ""
    val cardioDoneSummary: String,
    val keyLiftsNotes: String,
    val energyScore: Int?,
    val sorenessScore: Int?,
    val elbowScore: Int?,
    val photoCheckIn: String,
    val dailyTriggers: List<String>,
    val freeNotes: String,
)

@Serializable
data class AgentMeasurement(
    val date: String,
    val milestone: String,
    val waistCm: Float?,
    val upperArmRightCm: Float?,
    val upperArmLeftCm: Float?,
    val forearmRightCm: Float?,
    val forearmLeftCm: Float?,
    val chestCm: Float?,
    val thighRightCm: Float?,
    val notes: String,
)

@Serializable
data class AgentPhotoMetadata(
    val id: Long,
    val date: String,
    val poseId: String,
    val poseName: String,
    val subShot: String,
    val relativeFileName: String,
)

@Serializable
data class AgentExerciseOverride(
    val exerciseId: String,
    val customWeightKg: Float? = null,
    val preferredVariation: String? = null,
    val customNote: String? = null,
)

@Serializable
data class AgentWorldRadioRating(
    val cc: String,
    val country: String,
    val stationName: String,
    val date: String,
    val rating: Int,
    val note: String = "",
)

/**
 * Schema for two-way updates: an AI agent can hand the user a JSON file matching this shape
 * and they tap "Import Plan Patch" inside Forge's AI/Settings Hub.
 */
@Serializable
data class PlanOverridePayload(
    val schemaVersion: String = "1.0",
    val noteFromAgent: String = "",
    val day5OhpFirst: Boolean? = null,
    val targetCaloriesKcal: Int? = null,
    val targetProteinG: Int? = null,
    val targetSteps: Int? = null,
    val exerciseUpdates: List<AgentExerciseOverride> = emptyList(),
)
