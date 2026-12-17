package com.gymsettracker.app.data.repository

import androidx.room.withTransaction
import com.gymsettracker.app.data.local.BackupExerciseTemplate
import com.gymsettracker.app.data.local.BackupLoggedSet
import com.gymsettracker.app.data.local.BackupProfile
import com.gymsettracker.app.data.local.BackupWorkoutDay
import com.gymsettracker.app.data.local.BackupWorkoutSession
import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.ExerciseTemplateEntity
import com.gymsettracker.app.data.local.GymBackupPayload
import com.gymsettracker.app.data.local.GymDao
import com.gymsettracker.app.data.local.GymDatabase
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.data.local.SeedData
import com.gymsettracker.app.data.local.UserProfileEntity
import com.gymsettracker.app.data.local.WorkoutDayEntity
import com.gymsettracker.app.data.local.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

class GymRepository(
    private val database: GymDatabase
) {
    private val dao: GymDao = database.gymDao()
    private val seedMutex = Mutex()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val profileFlow: Flow<UserProfileEntity> = dao.observeProfile().map { it ?: SeedData.defaultProfile() }
    val daysFlow: Flow<List<WorkoutDayEntity>> = dao.observeAllDays()
    val exercisesFlow: Flow<List<ExerciseTemplateEntity>> = dao.observeAllExercises()
    val sessionsFlow: Flow<List<WorkoutSessionEntity>> = dao.observeAllSessions()
    val loggedSetsFlow: Flow<List<LoggedSetEntity>> = dao.observeAllLoggedSets()

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (dao.countDays() == 0) {
                database.withTransaction {
                    if (dao.countDays() == 0) {
                        dao.upsertProfile(SeedData.defaultProfile())
                        dao.insertDays(SeedData.defaultDays())
                        dao.insertExercises(SeedData.defaultExercises())
                    }
                }
            } else if (dao.getProfileOnce() == null) {
                val firstDayId = dao.getAllDaysOnce().firstOrNull()?.id ?: 1L
                dao.upsertProfile(SeedData.defaultProfile().copy(activeDayId = firstDayId))
            }
        }
    }

    suspend fun updateBodyWeight(weightKg: Double) {
        val current = dao.getProfileOnce() ?: SeedData.defaultProfile()
        val sanitized = weightKg.coerceIn(20.0, 300.0)
        dao.upsertProfile(current.copy(bodyWeightKg = sanitized))
    }

    suspend fun updateKeepScreenAwake(enabled: Boolean) {
        val current = dao.getProfileOnce() ?: SeedData.defaultProfile()
        dao.upsertProfile(current.copy(keepScreenAwake = enabled))
    }

    suspend fun updateWeightStep(stepKg: Double) {
        val current = dao.getProfileOnce() ?: SeedData.defaultProfile()
        dao.upsertProfile(current.copy(weightStepKg = stepKg))
    }

    suspend fun setActiveDay(dayId: Long) {
        val current = dao.getProfileOnce() ?: SeedData.defaultProfile()
        dao.upsertProfile(current.copy(activeDayId = dayId))
    }

    suspend fun recordSet(
        day: WorkoutDayEntity,
        exercise: ExerciseTemplateEntity,
        weightKg: Double,
        reps: Int,
        dateIso: String = LocalDate.now().toString()
    ): LoggedSetEntity {
        val now = System.currentTimeMillis()
        val profile = dao.getProfileOnce() ?: SeedData.defaultProfile()

        return database.withTransaction {
            val existingSession = dao.getSessionByDateAndDay(dateIso, day.id)
            val sessionId = if (existingSession != null) {
                dao.updateSession(
                    existingSession.copy(
                        dayNameSnapshot = day.name,
                        bodyWeightKgSnapshot = profile.bodyWeightKg,
                        updatedAtMillis = now
                    )
                )
                existingSession.id
            } else {
                dao.insertSession(
                    WorkoutSessionEntity(
                        dateIso = dateIso,
                        dayId = day.id,
                        dayNameSnapshot = day.name,
                        bodyWeightKgSnapshot = profile.bodyWeightKg,
                        startedAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }

            val sessionSets = dao.getSetsForSessionOnce(sessionId)
            val existingForExercise = sessionSets.count {
                it.exerciseTemplateId == exercise.id ||
                    it.exerciseName.equals(exercise.name, ignoreCase = true)
            }
            val newSet = LoggedSetEntity(
                sessionId = sessionId,
                exerciseTemplateId = exercise.id,
                exerciseName = exercise.name,
                category = exercise.category,
                setNumber = existingForExercise + 1,
                weightKg = weightKg.coerceAtLeast(0.0),
                reps = reps.coerceAtLeast(1),
                loggedAtMillis = now
            )
            val insertedId = dao.insertSet(newSet)
            newSet.copy(id = insertedId)
        }
    }

    suspend fun updateLoggedSet(set: LoggedSetEntity, newWeightKg: Double, newReps: Int) {
        dao.updateSet(
            set.copy(
                weightKg = newWeightKg.coerceAtLeast(0.0),
                reps = newReps.coerceAtLeast(1)
            )
        )
    }

    suspend fun deleteLoggedSet(set: LoggedSetEntity) {
        database.withTransaction {
            dao.deleteSet(set)
            val remaining = dao.getSetsForSessionOnce(set.sessionId)
            // Re-number sets for the same exercise in chronological order
            val sameExercise = remaining
                .filter {
                    (it.exerciseTemplateId != null && it.exerciseTemplateId == set.exerciseTemplateId) ||
                        it.exerciseName.equals(set.exerciseName, ignoreCase = true)
                }
                .sortedBy { it.loggedAtMillis }

            sameExercise.forEachIndexed { index, item ->
                val expectedSetNumber = index + 1
                if (item.setNumber != expectedSetNumber) {
                    dao.updateSet(item.copy(setNumber = expectedSetNumber))
                }
            }
            if (remaining.isEmpty()) {
                dao.getAllSessionsOnce()
                    .firstOrNull { it.id == set.sessionId }
                    ?.let { dao.deleteSession(it) }
            }
        }
    }

    suspend fun resetDayWorkout(dateIso: String, dayId: Long) {
        database.withTransaction {
            val session = dao.getSessionByDateAndDay(dateIso, dayId) ?: return@withTransaction
            dao.deleteSetsForSession(session.id)
            dao.deleteSession(session)
        }
    }

    // Routine Editor operations
    suspend fun addDay(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        val existing = dao.getAllDaysOnce()
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        return dao.insertDay(WorkoutDayEntity(name = trimmed, sortOrder = nextOrder))
    }

    suspend fun renameDay(day: WorkoutDayEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateDay(day.copy(name = trimmed))
        }
    }

    suspend fun deleteDay(day: WorkoutDayEntity) {
        database.withTransaction {
            dao.deleteDay(day)
            val remaining = dao.getAllDaysOnce()
            val profile = dao.getProfileOnce() ?: SeedData.defaultProfile()
            if (profile.activeDayId == day.id && remaining.isNotEmpty()) {
                dao.upsertProfile(profile.copy(activeDayId = remaining.first().id))
            }
        }
    }

    suspend fun moveDay(dayId: Long, moveUp: Boolean) {
        database.withTransaction {
            val days = dao.getAllDaysOnce().toMutableList()
            val idx = days.indexOfFirst { it.id == dayId }
            if (idx == -1) return@withTransaction
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in days.indices) return@withTransaction

            val item = days.removeAt(idx)
            days.add(targetIdx, item)
            val reindexed = days.mapIndexed { index, d -> d.copy(sortOrder = index) }
            dao.updateDays(reindexed)
        }
    }

    suspend fun addExercise(
        dayId: Long,
        name: String,
        category: ExerciseCategory,
        targetSets: Int,
        repRange: String,
        restSeconds: Int
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = dao.getExercisesForDayOnce(dayId)
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        dao.insertExercise(
            ExerciseTemplateEntity(
                dayId = dayId,
                name = trimmed,
                category = category,
                targetSets = targetSets.coerceIn(1, 20),
                repRange = repRange.trim().ifEmpty { "10–12" },
                restSeconds = restSeconds.coerceIn(15, 600),
                sortOrder = nextOrder
            )
        )
    }

    suspend fun updateExercise(exercise: ExerciseTemplateEntity) {
        dao.updateExercise(
            exercise.copy(
                name = exercise.name.trim().ifEmpty { exercise.name },
                targetSets = exercise.targetSets.coerceIn(1, 20),
                repRange = exercise.repRange.trim().ifEmpty { "10–12" },
                restSeconds = exercise.restSeconds.coerceIn(15, 600)
            )
        )
    }

    suspend fun deleteExercise(exercise: ExerciseTemplateEntity) {
        dao.deleteExercise(exercise)
    }

    suspend fun moveExercise(dayId: Long, exerciseId: Long, moveUp: Boolean) {
        database.withTransaction {
            val list = dao.getExercisesForDayOnce(dayId).toMutableList()
            val idx = list.indexOfFirst { it.id == exerciseId }
            if (idx == -1) return@withTransaction
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in list.indices) return@withTransaction

            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            dao.updateExercises(list.mapIndexed { index, ex -> ex.copy(sortOrder = index) })
        }
    }

    // Export / Import JSON Backup
    suspend fun exportBackupJson(): String {
        val profile = dao.getProfileOnce() ?: SeedData.defaultProfile()
        val days = dao.getAllDaysOnce()
        val exercises = dao.getAllExercisesOnce()
        val sessions = dao.getAllSessionsOnce()
        val sets = dao.getAllLoggedSetsOnce()

        val payload = GymBackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            profile = BackupProfile(
                bodyWeightKg = profile.bodyWeightKg,
                keepScreenAwake = profile.keepScreenAwake,
                activeDayId = profile.activeDayId,
                weightStepKg = profile.weightStepKg
            ),
            days = days.map { BackupWorkoutDay(it.id, it.name, it.sortOrder) },
            exercises = exercises.map {
                BackupExerciseTemplate(
                    id = it.id,
                    dayId = it.dayId,
                    name = it.name,
                    category = it.category,
                    targetSets = it.targetSets,
                    repRange = it.repRange,
                    restSeconds = it.restSeconds,
                    sortOrder = it.sortOrder
                )
            },
            sessions = sessions.map {
                BackupWorkoutSession(
                    id = it.id,
                    dateIso = it.dateIso,
                    dayId = it.dayId,
                    dayNameSnapshot = it.dayNameSnapshot,
                    bodyWeightKgSnapshot = it.bodyWeightKgSnapshot,
                    startedAtMillis = it.startedAtMillis,
                    updatedAtMillis = it.updatedAtMillis
                )
            },
            sets = sets.map {
                BackupLoggedSet(
                    id = it.id,
                    sessionId = it.sessionId,
                    exerciseTemplateId = it.exerciseTemplateId,
                    exerciseName = it.exerciseName,
                    category = it.category,
                    setNumber = it.setNumber,
                    weightKg = it.weightKg,
                    reps = it.reps,
                    loggedAtMillis = it.loggedAtMillis
                )
            }
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<ImportSummary> = runCatching {
        val payload = json.decodeFromString<GymBackupPayload>(rawJson)
        require(payload.schemaVersion == 1) { "Unsupported backup schema version: ${payload.schemaVersion}" }
        require(payload.days.isNotEmpty()) { "Backup contains no workout days." }

        val validDayIds = payload.days.map { it.id }.toSet()
        val resolvedActiveDayId = if (payload.profile.activeDayId in validDayIds) {
            payload.profile.activeDayId
        } else {
            payload.days.first().id
        }

        val profileEntity = UserProfileEntity(
            id = 1,
            bodyWeightKg = payload.profile.bodyWeightKg.coerceIn(20.0, 300.0),
            keepScreenAwake = payload.profile.keepScreenAwake,
            activeDayId = resolvedActiveDayId,
            weightStepKg = payload.profile.weightStepKg
        )
        val dayEntities = payload.days.map {
            WorkoutDayEntity(id = it.id, name = it.name, sortOrder = it.sortOrder)
        }
        val exerciseEntities = payload.exercises
            .filter { it.dayId in validDayIds }
            .map {
                ExerciseTemplateEntity(
                    id = it.id,
                    dayId = it.dayId,
                    name = it.name,
                    category = it.category,
                    targetSets = it.targetSets.coerceIn(1, 20),
                    repRange = it.repRange,
                    restSeconds = it.restSeconds.coerceIn(15, 600),
                    sortOrder = it.sortOrder
                )
            }
        val validSessionIds = payload.sessions.map { it.id }.toSet()
        val sessionEntities = payload.sessions.map {
            WorkoutSessionEntity(
                id = it.id,
                dateIso = it.dateIso,
                dayId = it.dayId,
                dayNameSnapshot = it.dayNameSnapshot,
                bodyWeightKgSnapshot = it.bodyWeightKgSnapshot,
                startedAtMillis = it.startedAtMillis,
                updatedAtMillis = it.updatedAtMillis
            )
        }
        val setEntities = payload.sets
            .filter { it.sessionId in validSessionIds }
            .map {
                LoggedSetEntity(
                    id = it.id,
                    sessionId = it.sessionId,
                    exerciseTemplateId = it.exerciseTemplateId,
                    exerciseName = it.exerciseName,
                    category = it.category,
                    setNumber = it.setNumber,
                    weightKg = it.weightKg,
                    reps = it.reps,
                    loggedAtMillis = it.loggedAtMillis
                )
            }

        dao.replaceAllData(
            profile = profileEntity,
            days = dayEntities,
            exercises = exerciseEntities,
            sessions = sessionEntities,
            sets = setEntities
        )
        ImportSummary(
            daysCount = dayEntities.size,
            sessionsCount = sessionEntities.size,
            setsCount = setEntities.size
        )
    }
}

data class ImportSummary(
    val daysCount: Int,
    val sessionsCount: Int,
    val setsCount: Int
)
