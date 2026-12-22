package com.attan.forge.data.model

import kotlinx.serialization.Serializable

enum class MuscleGroup(val label: String, val isFront: Boolean = true, val isBack: Boolean = false) {
    CHEST("Chest", true, false),
    UPPER_CHEST("Upper Chest", true, false),
    FRONT_DELT("Front Delts", true, false),
    SIDE_DELT("Side Delts", true, true),
    REAR_DELT("Rear Delts", false, true),
    BICEPS("Biceps", true, false),
    BRACHIALIS("Brachialis", true, false),
    TRICEPS("Triceps", true, true),
    FOREARMS_FLEXOR("Forearm Flexors", true, true),
    FOREARMS_EXTENSOR("Brachioradialis / Pronator", true, true),
    ABS("Core / Abs", true, false),
    LATS("Lats", true, true),
    UPPER_BACK("Mid / Upper Back", false, true),
    TRAPS("Traps", true, true),
    LOWER_BACK("Lower Back", false, true),
    GLUTES("Glutes", false, true),
    QUADS("Quads", true, false),
    HAMSTRINGS("Hamstrings", false, true),
    CALVES("Calves", true, true),
}

enum class EquipmentType(val label: String, val barWeightKg: Float? = null) {
    BARBELL("Barbell", 20f),
    EZ_BAR("EZ Bar", 10f),
    DUMBBELL("Dumbbell"),
    CABLE("Cable"),
    MACHINE("Machine"),
    BODYWEIGHT("Bodyweight"),
    BAND("Band / Mat"),
    STRAP_CABLE("Wrist Strap / Cable"),
    TREADMILL("Treadmill"),
    BIKE("Stationary Bike"),
    ELLIPTICAL("Elliptical"),
}

enum class AnimType {
    // Pull
    DEADLIFT,
    PULL_UP,
    LAT_PULLDOWN,
    SINGLE_ARM_DB_ROW,
    SEATED_CABLE_ROW,
    CHEST_SUPPORTED_ROW,
    FACE_PULL,
    BICEP_CURL,
    HAMMER_CURL,
    // Push
    FLAT_BENCH_PRESS,
    INCLINE_DB_PRESS,
    OVERHEAD_PRESS,
    LATERAL_RAISE,
    OVERHEAD_TRICEP_EXT,
    TRICEP_PUSHDOWN,
    // Legs + Core + Forearms
    LEG_PRESS,
    GOBLET_SQUAT,
    WALKING_LUNGES,
    ROMANIAN_DEADLIFT,
    LEG_CURL,
    CALF_RAISE,
    PLANK,
    WRIST_CURL,
    STRAP_PRONATION,
    REVERSE_EZ_CURL,
    HANGING_KNEE_RAISE,
    // Warmups
    ARM_CIRCLES,
    BAND_PULL_APART,
    CAT_COW,
    BODYWEIGHT_SQUAT,
    SCAPULAR_PUSHUP,
    LEG_SWINGS,
    GLUTE_BRIDGE,
    INCHWORM,
    // Cooldown stretches
    STRETCH_BACK,
    STRETCH_BICEP,
    STRETCH_SHOULDER,
    STRETCH_HAMSTRING,
    STRETCH_CHEST,
    STRETCH_TRICEP,
    STRETCH_HIP_FLEXOR,
    STRETCH_QUAD,
    STRETCH_CALF,
    // Cardio
    CARDIO_WALK_JOG,
    CARDIO_BIKE,
    CARDIO_ELLIPTICAL,
}

enum class ProgressionRuleType {
    WARMUP_ONLY,
    REPS_TARGET_WEIGHT_JUMP,
    REPS_TARGET_PER_DB_JUMP,
    DURATION_TARGET_HOLD_JUMP,
    BODYWEIGHT_TO_VARIATION,
}

data class ExerciseVariation(
    val id: String,
    val label: String,
    val note: String,
    val animType: AnimType? = null,
)

data class ExerciseGuide(
    val id: String,
    val name: String,
    val shortName: String,
    val category: String, // "PULL", "PUSH", "LEGS", "CORE", "FOREARM", "WARMUP", "STRETCH"
    val equipment: EquipmentType,
    val animType: AnimType,
    val primaryMuscles: List<MuscleGroup>,
    val secondaryMuscles: List<MuscleGroup>,
    val beginnerOneLiner: String,
    val setupSteps: List<String>,
    val formCues: List<String>,
    val commonMistakes: List<String>,
    val tempoLabel: String, // e.g. "3-1-1-0"
    val breathingCue: String, // e.g. "Inhale down · Exhale up"
    val isTendonSensitive: Boolean = false,
    val tendonNote: String? = null,
    val isPerSideOrDb: Boolean = false,
    val isTimedHold: Boolean = false,
    val variations: List<ExerciseVariation> = emptyList(),
)

data class PlannedExerciseSlot(
    val slotKey: String,
    val orderLabel: String,
    val exerciseId: String,
    val displayTitle: String,
    val sets: Int,
    val minReps: Int,
    val maxReps: Int,
    val isWarmupSet: Boolean = false,
    val isTimedSeconds: Boolean = false,
    val restSeconds: Int,
    val restLabel: String,
    val estimatedMinutes: Int,
    val defaultWeightKg: Float?,
    val weightDisplayNote: String,
    val weightIncrementKg: Float,
    val progressionRuleText: String,
    val progressionType: ProgressionRuleType,
    val specialNote: String? = null,
    val isArmPriorityMove: Boolean = false,
)

data class QuickMovementItem(
    val id: String,
    val name: String,
    val prescription: String,
    val animType: AnimType,
    val cue: String,
    val durationSec: Int = 45,
)

data class CardioIntervalPhase(
    val label: String, // "WALK", "JOG", "BRISK WALK", "ZONE 2"
    val speedKmh: Float,
    val inclinePercent: Float,
    val durationSec: Int,
    val isHighEffort: Boolean,
)

data class CardioWeekPlan(
    val weekRangeLabel: String, // "Week 1–2"
    val startWeek: Int,
    val endWeek: Int,
    val jogDayTitle: String,
    val jogDayDescription: String,
    val jogPhases: List<CardioIntervalPhase>,
    val jogRounds: Int,
    val lowImpactTitle: String,
    val lowImpactDescription: String,
    val finisherDescription: String,
    val weeklyTotalLabel: String,
)

data class WorkoutDayTemplate(
    val dayNumber: Int, // 1..7
    val weekdayDefault: String, // "Wed".."Tue"
    val title: String, // "Day 1 — Pull"
    val shortTitle: String, // "PULL"
    val splitKey: String, // "PULL", "PUSH", "LEGS", "REST"
    val subtitle: String,
    val isArmPriority: Boolean = false,
    val isRestDay: Boolean = false,
    val warmupMinutes: String = "8–10 min",
    val warmups: List<QuickMovementItem> = emptyList(),
    val exercises: List<PlannedExerciseSlot> = emptyList(),
    val cardio1IsJogProgression: Boolean = false,
    val cardio1Label: String = "",
    val cardio1Sublabel: String = "",
    val cardio1CanSwapToIncline: Boolean = false,
    val cardio2Optional: Boolean = false,
    val cardio2Label: String = "",
    val cardio2Sublabel: String = "",
    val cooldownMinutes: String = "5–8 min",
    val cooldowns: List<QuickMovementItem> = emptyList(),
    val dayNote: String? = null,
)

data class PhotoPoseSpec(
    val poseId: String,
    val poseNumber: Int,
    val name: String,
    val subShots: List<String>, // e.g. ["Right", "Left"] or ["Pronated", "Neutral"] or [""]
    val execution: String,
    val tracks: String,
)

data class AchievementSpec(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val xpReward: Int,
)

@Serializable
data class ProgressionAlert(
    val exerciseId: String,
    val exerciseName: String,
    val currentWeightKg: Float,
    val suggestedWeightKg: Float,
    val reason: String,
    val lastSetSummary: String,
)

data class ActiveRank(
    val level: Int,
    val title: String,
    val currentXp: Int,
    val xpForLevelStart: Int,
    val xpForNextLevel: Int,
) {
    val progressFraction: Float
        get() = ((currentXp - xpForLevelStart).toFloat() / (xpForNextLevel - xpForLevelStart).coerceAtLeast(1)).coerceIn(0f, 1f)
}
