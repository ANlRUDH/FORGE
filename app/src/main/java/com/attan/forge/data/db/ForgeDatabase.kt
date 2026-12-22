package com.attan.forge.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutSessionEntity::class,
        SetLogEntity::class,
        DailyLogEntity::class,
        MeasurementEntity::class,
        PhotoEntryEntity::class,
        AchievementEntity::class,
        ExerciseOverrideEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ForgeDatabase : RoomDatabase() {
    abstract fun forgeDao(): ForgeDao

    companion object {
        @Volatile
        private var INSTANCE: ForgeDatabase? = null

        fun getInstance(context: Context): ForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ForgeDatabase::class.java,
                    "forge_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
