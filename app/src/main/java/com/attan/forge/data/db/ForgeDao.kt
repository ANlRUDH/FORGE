package com.attan.forge.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ForgeDao {
    // --- Sessions ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtMs DESC")
    fun observeAllSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtMs DESC")
    suspend fun getAllSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE status = 'InProgress' ORDER BY startedAtMs DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE status = 'InProgress' ORDER BY startedAtMs DESC LIMIT 1")
    suspend fun getActiveSession(): WorkoutSessionEntity?

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    // --- Sets ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(setLog: SetLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<SetLogEntity>)

    @Update
    suspend fun updateSet(setLog: SetLogEntity)

    @Query("DELETE FROM set_logs WHERE sessionId = :sessionId")
    suspend fun deleteSetsForSession(sessionId: Long)

    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId ORDER BY id ASC")
    fun observeSetsForSession(sessionId: Long): Flow<List<SetLogEntity>>

    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getSetsForSession(sessionId: Long): List<SetLogEntity>

    @Query("SELECT * FROM set_logs ORDER BY date DESC, sessionId DESC, setIndex ASC")
    fun observeAllSets(): Flow<List<SetLogEntity>>

    @Query("SELECT * FROM set_logs ORDER BY date ASC, sessionId ASC, setIndex ASC")
    suspend fun getAllSets(): List<SetLogEntity>

    @Query("SELECT * FROM set_logs WHERE exerciseId = :exerciseId AND completed = 1 AND isWarmup = 0 ORDER BY date DESC, id DESC LIMIT 24")
    suspend fun getRecentWorkingSetsForExercise(exerciseId: String): List<SetLogEntity>

    // --- Daily Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    fun observeAllDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY date ASC")
    suspend fun getAllDailyLogsAsc(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    suspend fun getDailyLog(date: String): DailyLogEntity?

    // --- Weekly Measurements ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeasurement(measurement: MeasurementEntity)

    @Query("SELECT * FROM weekly_measurements ORDER BY date ASC")
    fun observeAllMeasurements(): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM weekly_measurements ORDER BY date ASC")
    suspend fun getAllMeasurementsAsc(): List<MeasurementEntity>

    // --- Photos ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PhotoEntryEntity): Long

    @Query("SELECT * FROM photo_entries ORDER BY date DESC, capturedAtMs DESC")
    fun observeAllPhotos(): Flow<List<PhotoEntryEntity>>

    @Query("SELECT * FROM photo_entries ORDER BY date ASC, capturedAtMs ASC")
    suspend fun getAllPhotosAsc(): List<PhotoEntryEntity>

    @Query("DELETE FROM photo_entries WHERE id = :id")
    suspend fun deletePhoto(id: Long)

    // --- Achievements ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(achievement: AchievementEntity): Long

    @Query("SELECT * FROM achievements ORDER BY unlockedAtMs DESC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievements(): List<AchievementEntity>

    // --- Exercise Overrides ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: ExerciseOverrideEntity)

    @Query("SELECT * FROM exercise_overrides")
    fun observeOverrides(): Flow<List<ExerciseOverrideEntity>>

    @Query("SELECT * FROM exercise_overrides")
    suspend fun getAllOverrides(): List<ExerciseOverrideEntity>

    // --- Utility ---
    @Query("DELETE FROM workout_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM set_logs")
    suspend fun clearSets()

    @Query("DELETE FROM daily_logs")
    suspend fun clearDailyLogs()

    @Query("DELETE FROM weekly_measurements")
    suspend fun clearMeasurements()

    @Query("DELETE FROM photo_entries")
    suspend fun clearPhotos()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM exercise_overrides")
    suspend fun clearOverrides()
}
