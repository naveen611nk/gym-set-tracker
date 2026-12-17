package com.gymsettracker.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.Serializable

@Serializable
enum class ExerciseCategory(
    val displayName: String,
    val defaultRestSeconds: Int,
    val recommendedRangeText: String
) {
    COMPOUND("Compound", 105, "90–120s"),
    ISOLATION("Isolation", 75, "60–90s"),
    ABS("Abs", 50, "45–60s")
}

class GymTypeConverters {
    @TypeConverter
    fun fromCategory(category: ExerciseCategory): String = category.name

    @TypeConverter
    fun toCategory(raw: String): ExerciseCategory =
        runCatching { ExerciseCategory.valueOf(raw) }.getOrDefault(ExerciseCategory.COMPOUND)
}

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val bodyWeightKg: Double = 73.0,
    val keepScreenAwake: Boolean = false,
    val activeDayId: Long = 3L,
    val weightStepKg: Double = 2.5
)

@Entity(tableName = "workout_days")
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int
)

@Entity(
    tableName = "exercise_templates",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dayId")]
)
data class ExerciseTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayId: Long,
    val name: String,
    val category: ExerciseCategory,
    val targetSets: Int,
    val repRange: String,
    val restSeconds: Int,
    val sortOrder: Int
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index("dateIso"), Index("dayId")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val dayId: Long,
    val dayNameSnapshot: String,
    val bodyWeightKgSnapshot: Double,
    val startedAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "logged_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseTemplateId"), Index("exerciseName")]
)
data class LoggedSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val exerciseTemplateId: Long?,
    val exerciseName: String,
    val category: ExerciseCategory,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val loggedAtMillis: Long
)
