package com.gymsettracker.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class SessionWithSets(
    val session: WorkoutSessionEntity,
    val sets: List<LoggedSetEntity>
)

@Dao
interface GymDao {

    // Profile
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    // Days
    @Query("SELECT * FROM workout_days ORDER BY sortOrder ASC, id ASC")
    fun observeAllDays(): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM workout_days ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllDaysOnce(): List<WorkoutDayEntity>

    @Query("SELECT COUNT(*) FROM workout_days")
    suspend fun countDays(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: WorkoutDayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<WorkoutDayEntity>)

    @Update
    suspend fun updateDay(day: WorkoutDayEntity)

    @Update
    suspend fun updateDays(days: List<WorkoutDayEntity>)

    @Delete
    suspend fun deleteDay(day: WorkoutDayEntity)

    // Exercises
    @Query("SELECT * FROM exercise_templates ORDER BY dayId ASC, sortOrder ASC, id ASC")
    fun observeAllExercises(): Flow<List<ExerciseTemplateEntity>>

    @Query("SELECT * FROM exercise_templates ORDER BY dayId ASC, sortOrder ASC, id ASC")
    suspend fun getAllExercisesOnce(): List<ExerciseTemplateEntity>

    @Query("SELECT * FROM exercise_templates WHERE dayId = :dayId ORDER BY sortOrder ASC, id ASC")
    suspend fun getExercisesForDayOnce(dayId: Long): List<ExerciseTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseTemplateEntity>)

    @Update
    suspend fun updateExercise(exercise: ExerciseTemplateEntity)

    @Update
    suspend fun updateExercises(exercises: List<ExerciseTemplateEntity>)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseTemplateEntity)

    // Sessions
    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC, updatedAtMillis DESC")
    fun observeAllSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC, updatedAtMillis DESC")
    suspend fun getAllSessionsOnce(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso AND dayId = :dayId LIMIT 1")
    suspend fun getSessionByDateAndDay(dateIso: String, dayId: Long): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso AND dayId = :dayId LIMIT 1")
    fun observeSessionByDateAndDay(dateIso: String, dayId: Long): Flow<WorkoutSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    // Logged Sets
    @Query("SELECT * FROM logged_sets ORDER BY loggedAtMillis ASC, id ASC")
    fun observeAllLoggedSets(): Flow<List<LoggedSetEntity>>

    @Query("SELECT * FROM logged_sets ORDER BY loggedAtMillis ASC, id ASC")
    suspend fun getAllLoggedSetsOnce(): List<LoggedSetEntity>

    @Query("SELECT * FROM logged_sets WHERE sessionId = :sessionId ORDER BY loggedAtMillis ASC, id ASC")
    fun observeSetsForSession(sessionId: Long): Flow<List<LoggedSetEntity>>

    @Query("SELECT * FROM logged_sets WHERE sessionId = :sessionId ORDER BY loggedAtMillis ASC, id ASC")
    suspend fun getSetsForSessionOnce(sessionId: Long): List<LoggedSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: LoggedSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<LoggedSetEntity>)

    @Update
    suspend fun updateSet(set: LoggedSetEntity)

    @Delete
    suspend fun deleteSet(set: LoggedSetEntity)

    @Query("DELETE FROM logged_sets WHERE sessionId = :sessionId")
    suspend fun deleteSetsForSession(sessionId: Long)

    // Clear all tables for JSON import
    @Query("DELETE FROM logged_sets")
    suspend fun clearLoggedSets()

    @Query("DELETE FROM workout_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM exercise_templates")
    suspend fun clearExercises()

    @Query("DELETE FROM workout_days")
    suspend fun clearDays()

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()

    @Transaction
    suspend fun replaceAllData(
        profile: UserProfileEntity,
        days: List<WorkoutDayEntity>,
        exercises: List<ExerciseTemplateEntity>,
        sessions: List<WorkoutSessionEntity>,
        sets: List<LoggedSetEntity>
    ) {
        clearLoggedSets()
        clearSessions()
        clearExercises()
        clearDays()
        clearProfile()

        upsertProfile(profile)
        if (days.isNotEmpty()) insertDays(days)
        if (exercises.isNotEmpty()) insertExercises(exercises)
        if (sessions.isNotEmpty()) insertSessions(sessions)
        if (sets.isNotEmpty()) insertSets(sets)
    }
}
