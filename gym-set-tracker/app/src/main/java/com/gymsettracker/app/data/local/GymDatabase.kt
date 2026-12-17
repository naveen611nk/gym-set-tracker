package com.gymsettracker.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        UserProfileEntity::class,
        WorkoutDayEntity::class,
        ExerciseTemplateEntity::class,
        WorkoutSessionEntity::class,
        LoggedSetEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(GymTypeConverters::class)
abstract class GymDatabase : RoomDatabase() {
    abstract fun gymDao(): GymDao

    companion object {
        @Volatile
        private var INSTANCE: GymDatabase? = null

        fun getInstance(context: Context): GymDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymDatabase::class.java,
                    "gym_set_tracker.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
