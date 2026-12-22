package com.attan.forge.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_sessions",
    indices = [Index("date"), Index("planDayNumber")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // ISO yyyy-MM-dd
    val planDayNumber: Int, // 1..6
    val planDayTitle: String,
    val startedAtMs: Long,
    val finishedAtMs: Long? = null,
    val durationSeconds: Int = 0,
    val status: String = "InProgress", // "InProgress", "Y", "Partial"
    val warmupCompleted: Boolean = false,
    val warmupCheckedKeys: String = "", // comma-separated ids
    val cardio1Completed: Boolean = false,
    val cardio1Type: String = "", // e.g. "Walk/Jog", "Incline Walk", "Bike"
    val cardio1Minutes: Int = 0,
    val cardio1AvgHrOrRpe: String = "",
    val cardio2Completed: Boolean = false,
    val cardio2Minutes: Int = 0,
    val cooldownCompleted: Boolean = false,
    val cooldownCheckedKeys: String = "",
    val totalVolumeKg: Float = 0f,
    val prCount: Int = 0,
    val xpEarned: Int = 0,
    val energyScore: Int? = null,
    val sorenessScore: Int? = null,
    val elbowScore: Int? = null,
    val notes: String = "",
)

@Entity(
    tableName = "set_logs",
    indices = [Index("sessionId"), Index("exerciseId"), Index("date")]
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val date: String,
    val slotKey: String,
    val exerciseId: String,
    val exerciseName: String,
    val setIndex: Int, // 1-based
    val isWarmup: Boolean,
    val weightKg: Float? = null,
    val reps: Int? = null,
    val durationSec: Int? = null,
    val rir: Int? = null,
    val completed: Boolean = false,
    val isPr: Boolean = false,
    val variation: String = "",
    val restActualSec: Int? = null,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val date: String, // ISO yyyy-MM-dd
    val planDayLabel: String = "",
    val morningWeightKg: Float? = null,
    val sleepHrs: Float? = null,
    val caloriesKcal: Int? = null,
    val proteinG: Int? = null,
    val steps: Int? = null,
    val workoutDone: String = "", // "Y", "Partial", "Rest", "Missed", ""
    val cardioDoneSummary: String = "",
    val keyLiftsNotes: String = "",
    val energyScore: Int? = null,
    val sorenessScore: Int? = null,
    val elbowScore: Int? = null,
    val photoCheckIn: String = "",
    val dailyTriggersCsv: String = "",
    val freeNotes: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "weekly_measurements")
data class MeasurementEntity(
    @PrimaryKey val date: String, // ISO yyyy-MM-dd (Wednesdays)
    val milestone: String = "",
    val waistCm: Float? = null,
    val upperArmRightCm: Float? = null,
    val upperArmLeftCm: Float? = null,
    val forearmRightCm: Float? = null,
    val forearmLeftCm: Float? = null,
    val chestCm: Float? = null,
    val thighRightCm: Float? = null,
    val notes: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "photo_entries",
    indices = [Index("date"), Index("poseId")]
)
data class PhotoEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val poseId: String,
    val poseName: String,
    val subShot: String, // "Front", "Right", "Left", "Pronated", "Neutral", etc.
    val filePath: String, // absolute internal app file path
    val relativeFileName: String,
    val capturedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlockedAtMs: Long,
    val xpGranted: Int,
)

@Entity(tableName = "exercise_overrides")
data class ExerciseOverrideEntity(
    @PrimaryKey val exerciseId: String,
    val customWeightKg: Float? = null,
    val preferredVariation: String? = null,
    val customNote: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
)
