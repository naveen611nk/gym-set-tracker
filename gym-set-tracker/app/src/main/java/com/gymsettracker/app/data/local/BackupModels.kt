package com.gymsettracker.app.data.local

import kotlinx.serialization.Serializable

@Serializable
data class GymBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val profile: BackupProfile,
    val days: List<BackupWorkoutDay>,
    val exercises: List<BackupExerciseTemplate>,
    val sessions: List<BackupWorkoutSession>,
    val sets: List<BackupLoggedSet>
)

@Serializable
data class BackupProfile(
    val bodyWeightKg: Double,
    val keepScreenAwake: Boolean = false,
    val activeDayId: Long,
    val weightStepKg: Double = 2.5
)

@Serializable
data class BackupWorkoutDay(
    val id: Long,
    val name: String,
    val sortOrder: Int
)

@Serializable
data class BackupExerciseTemplate(
    val id: Long,
    val dayId: Long,
    val name: String,
    val category: ExerciseCategory,
    val targetSets: Int,
    val repRange: String,
    val restSeconds: Int,
    val sortOrder: Int
)

@Serializable
data class BackupWorkoutSession(
    val id: Long,
    val dateIso: String,
    val dayId: Long,
    val dayNameSnapshot: String,
    val bodyWeightKgSnapshot: Double,
    val startedAtMillis: Long,
    val updatedAtMillis: Long
)

@Serializable
data class BackupLoggedSet(
    val id: Long,
    val sessionId: Long,
    val exerciseTemplateId: Long? = null,
    val exerciseName: String,
    val category: ExerciseCategory,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val loggedAtMillis: Long
)
