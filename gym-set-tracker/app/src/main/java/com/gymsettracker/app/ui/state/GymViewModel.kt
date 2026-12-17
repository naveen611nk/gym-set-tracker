package com.gymsettracker.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gymsettracker.app.GymSetTrackerApp
import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.ExerciseTemplateEntity
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.data.local.SeedData
import com.gymsettracker.app.data.local.UserProfileEntity
import com.gymsettracker.app.data.local.WorkoutDayEntity
import com.gymsettracker.app.data.local.WorkoutSessionEntity
import com.gymsettracker.app.domain.ExercisePrSummary
import com.gymsettracker.app.domain.OverloadAdvisor
import com.gymsettracker.app.domain.WorkoutSummaryFormatter
import com.gymsettracker.app.timer.RestTimerBus
import com.gymsettracker.app.timer.RestTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SessionHistoryItem(
    val session: WorkoutSessionEntity,
    val sets: List<LoggedSetEntity>,
    val totalVolumeKg: Double
)

data class ExerciseProgressItem(
    val exercise: ExerciseTemplateEntity,
    val completedSets: Int,
    val isCurrent: Boolean
)

data class GymUiState(
    val isReady: Boolean = false,
    val profile: UserProfileEntity = SeedData.defaultProfile(),
    val days: List<WorkoutDayEntity> = emptyList(),
    val activeDay: WorkoutDayEntity? = null,
    val exercisesForActiveDay: List<ExerciseProgressItem> = emptyList(),
    val allExercisesByDayId: Map<Long, List<ExerciseTemplateEntity>> = emptyMap(),
    val currentExercise: ExerciseTemplateEntity? = null,
    val currentExerciseCompletedSets: Int = 0,
    val inputWeightKg: Double = 25.0,
    val inputReps: Int = 10,
    val overloadHint: String? = null,
    val todayDateIso: String = LocalDate.now().toString(),
    val todaySets: List<LoggedSetEntity> = emptyList(),
    val todayCompletedSetsCount: Int = 0,
    val todayTotalTargetSetsCount: Int = 0,
    val todayTotalVolumeKg: Double = 0.0,
    val restTimer: RestTimerState = RestTimerState(),
    val historySessions: List<SessionHistoryItem> = emptyList(),
    val personalRecords: List<ExercisePrSummary> = emptyList(),
    val toastMessage: String? = null
)

private data class LocalSelectionState(
    val selectedExerciseId: Long? = null,
    val weightInput: Double? = null,
    val repsInput: Int? = null,
    val prefillKey: String? = null,
    val toastMessage: String? = null
)

class GymViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GymSetTrackerApp
    private val repository = app.repository
    private val timerController = app.restTimerController

    private val selectionState = MutableStateFlow(LocalSelectionState())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val dbFlow = combine(
        repository.profileFlow,
        repository.daysFlow,
        repository.exercisesFlow,
        repository.sessionsFlow,
        repository.loggedSetsFlow
    ) { profile, days, exercises, sessions, sets ->
        DbSnapshot(profile, days, exercises, sessions, sets)
    }

    val uiState: StateFlow<GymUiState> = combine(
        dbFlow,
        RestTimerBus.state,
        selectionState
    ) { db, timer, local ->
        val todayIso = LocalDate.now().toString()
        val days = db.days
        val activeDay = days.firstOrNull { it.id == db.profile.activeDayId } ?: days.firstOrNull()
        val allExercisesByDay = db.exercises.groupBy { it.dayId }
        val activeExercises = activeDay?.let { allExercisesByDay[it.id].orEmpty() }.orEmpty()

        val todaySession = activeDay?.let { day ->
            db.sessions.firstOrNull { it.dateIso == todayIso && it.dayId == day.id }
        }
        val setsBySessionId = db.sets.groupBy { it.sessionId }
        val todaySets = todaySession?.let { setsBySessionId[it.id].orEmpty() }
            ?.sortedBy { it.loggedAtMillis }
            .orEmpty()

        // Group today's sets by exercise (matching id or case-insensitive name)
        fun setsForExerciseIn(exercise: ExerciseTemplateEntity, list: List<LoggedSetEntity>): List<LoggedSetEntity> {
            return list.filter {
                it.exerciseTemplateId == exercise.id ||
                    it.exerciseName.equals(exercise.name, ignoreCase = true)
            }
        }

        // Determine current exercise
        val currentExercise = activeExercises.firstOrNull { it.id == local.selectedExerciseId }
            ?: activeExercises.firstOrNull { ex ->
                setsForExerciseIn(ex, todaySets).size < ex.targetSets
            }
            ?: activeExercises.firstOrNull()

        val todayForCurrent = currentExercise?.let { setsForExerciseIn(it, todaySets) }.orEmpty()

        // Previous sessions (exclude today's active session)
        val sessionsById = db.sessions.associateBy { it.id }
        val previousSessionSetsForCurrent = if (currentExercise != null) {
            val prevSession = db.sessions
                .filter { it.id != todaySession?.id && (it.dateIso < todayIso || it.dayId != activeDay?.id) }
                .sortedWith(compareByDescending<WorkoutSessionEntity> { it.dateIso }.thenByDescending { it.updatedAtMillis })
                .firstOrNull { sess ->
                    setsForExerciseIn(currentExercise, setsBySessionId[sess.id].orEmpty()).isNotEmpty()
                }
            prevSession?.let { setsForExerciseIn(currentExercise, setsBySessionId[it.id].orEmpty()) }.orEmpty()
        } else {
            emptyList()
        }

        val preFill = currentExercise?.let {
            OverloadAdvisor.computePreFillAndHint(
                exercise = it,
                todaySetsForExercise = todayForCurrent,
                previousSessionSetsForExercise = previousSessionSetsForCurrent
            )
        }

        val expectedPrefillKey = "${activeDay?.id}_${currentExercise?.id}_${todayForCurrent.size}"
        val useStoredInput = local.prefillKey == expectedPrefillKey
        val resolvedWeight = if (useStoredInput && local.weightInput != null) {
            local.weightInput
        } else {
            preFill?.weightKg ?: 25.0
        }
        val resolvedReps = if (useStoredInput && local.repsInput != null) {
            local.repsInput
        } else {
            preFill?.reps ?: 10
        }

        val progressItems = activeExercises.map { ex ->
            val count = setsForExerciseIn(ex, todaySets).size
            ExerciseProgressItem(
                exercise = ex,
                completedSets = count,
                isCurrent = ex.id == currentExercise?.id
            )
        }

        val totalTargetSets = activeExercises.sumOf { it.targetSets }
        val totalCompletedSets = progressItems.sumOf { minOf(it.completedSets, it.exercise.targetSets) }

        val historyItems = db.sessions.mapNotNull { sess ->
            val sessSets = setsBySessionId[sess.id].orEmpty().sortedBy { it.loggedAtMillis }
            if (sessSets.isEmpty()) return@mapNotNull null
            SessionHistoryItem(
                session = sess,
                sets = sessSets,
                totalVolumeKg = WorkoutSummaryFormatter.calculateTotalVolumeKg(sessSets)
            )
        }

        val prs = WorkoutSummaryFormatter.computePersonalRecords(db.sets, sessionsById)

        GymUiState(
            isReady = days.isNotEmpty(),
            profile = db.profile,
            days = days,
            activeDay = activeDay,
            exercisesForActiveDay = progressItems,
            allExercisesByDayId = allExercisesByDay,
            currentExercise = currentExercise,
            currentExerciseCompletedSets = todayForCurrent.size,
            inputWeightKg = resolvedWeight,
            inputReps = resolvedReps,
            overloadHint = preFill?.overloadHint,
            todayDateIso = todayIso,
            todaySets = todaySets,
            todayCompletedSetsCount = totalCompletedSets,
            todayTotalTargetSetsCount = totalTargetSets,
            todayTotalVolumeKg = WorkoutSummaryFormatter.calculateTotalVolumeKg(todaySets),
            restTimer = timer,
            historySessions = historyItems,
            personalRecords = prs,
            toastMessage = local.toastMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GymUiState()
    )

    fun selectExercise(exerciseId: Long) {
        selectionState.update {
            it.copy(
                selectedExerciseId = exerciseId,
                weightInput = null,
                repsInput = null,
                prefillKey = null
            )
        }
    }

    fun selectDay(dayId: Long) {
        viewModelScope.launch {
            repository.setActiveDay(dayId)
            selectionState.update {
                it.copy(
                    selectedExerciseId = null,
                    weightInput = null,
                    repsInput = null,
                    prefillKey = null
                )
            }
        }
    }

    fun adjustInputWeight(deltaKg: Double) {
        val snap = uiState.value
        val key = "${snap.activeDay?.id}_${snap.currentExercise?.id}_${snap.currentExerciseCompletedSets}"
        val nextWeight = ((snap.inputWeightKg + deltaKg).coerceIn(0.0, 500.0) * 10.0).toLong() / 10.0
        selectionState.update {
            it.copy(
                weightInput = nextWeight,
                repsInput = snap.inputReps,
                prefillKey = key
            )
        }
    }

    fun setExactInputWeight(weightKg: Double) {
        val snap = uiState.value
        val key = "${snap.activeDay?.id}_${snap.currentExercise?.id}_${snap.currentExerciseCompletedSets}"
        selectionState.update {
            it.copy(
                weightInput = weightKg.coerceIn(0.0, 500.0),
                repsInput = snap.inputReps,
                prefillKey = key
            )
        }
    }

    fun adjustInputReps(deltaReps: Int) {
        val snap = uiState.value
        val key = "${snap.activeDay?.id}_${snap.currentExercise?.id}_${snap.currentExerciseCompletedSets}"
        val nextReps = (snap.inputReps + deltaReps).coerceIn(1, 100)
        selectionState.update {
            it.copy(
                weightInput = snap.inputWeightKg,
                repsInput = nextReps,
                prefillKey = key
            )
        }
    }

    fun setExactInputReps(reps: Int) {
        val snap = uiState.value
        val key = "${snap.activeDay?.id}_${snap.currentExercise?.id}_${snap.currentExerciseCompletedSets}"
        selectionState.update {
            it.copy(
                weightInput = snap.inputWeightKg,
                repsInput = reps.coerceIn(1, 100),
                prefillKey = key
            )
        }
    }

    fun setWeightStep(stepKg: Double) {
        viewModelScope.launch {
            repository.updateWeightStep(stepKg)
        }
    }

    fun updateBodyWeight(weightKg: Double) {
        viewModelScope.launch {
            repository.updateBodyWeight(weightKg)
            showToast("Body weight updated to ${OverloadAdvisor.formatWeight(weightKg)} kg")
        }
    }

    fun toggleKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateKeepScreenAwake(enabled)
        }
    }

    fun recordSetAndGuideNext() {
        val snap = uiState.value
        val day = snap.activeDay ?: return
        val exercise = snap.currentExercise ?: return
        val weight = snap.inputWeightKg
        val reps = snap.inputReps

        viewModelScope.launch {
            repository.recordSet(
                day = day,
                exercise = exercise,
                weightKg = weight,
                reps = reps,
                dateIso = snap.todayDateIso
            )

            val updatedCompletedForCurrent = snap.currentExerciseCompletedSets + 1
            val currentItems = snap.exercisesForActiveDay
            val nextExercise = if (updatedCompletedForCurrent >= exercise.targetSets) {
                val currentIdx = currentItems.indexOfFirst { it.exercise.id == exercise.id }
                val afterCurrent = currentItems
                    .drop(if (currentIdx >= 0) currentIdx + 1 else 0)
                    .firstOrNull { it.completedSets < it.exercise.targetSets }
                val anyIncomplete = currentItems
                    .firstOrNull { it.exercise.id != exercise.id && it.completedSets < it.exercise.targetSets }
                afterCurrent ?: anyIncomplete ?: exercise.let { null }
            } else {
                null
            }

            val nextTargetExercise = nextExercise?.exercise ?: exercise
            val nextPrompt = if (updatedCompletedForCurrent < exercise.targetSets) {
                "Next: Set ${updatedCompletedForCurrent + 1} of ${exercise.targetSets}"
            } else if (nextExercise != null) {
                "Next: ${nextExercise.exercise.name} (Set ${nextExercise.completedSets + 1} of ${nextExercise.exercise.targetSets})"
            } else {
                "Workout target complete!"
            }

            selectionState.update {
                it.copy(
                    selectedExerciseId = nextTargetExercise.id,
                    weightInput = null,
                    repsInput = null,
                    prefillKey = null
                )
            }

            timerController.startRestTimer(
                durationSeconds = exercise.restSeconds,
                exerciseName = exercise.name,
                nextPrompt = nextPrompt
            )
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        timerController.adjustRestTimer(deltaSeconds)
    }

    fun skipRestTimer() {
        timerController.skipRestTimer()
    }

    fun dismissCompletedTimerBanner() {
        timerController.dismissCompletedBanner()
    }

    fun updateLoggedSet(set: LoggedSetEntity, weightKg: Double, reps: Int) {
        viewModelScope.launch {
            repository.updateLoggedSet(set, weightKg, reps)
            showToast("Updated ${set.exerciseName} Set ${set.setNumber}")
        }
    }

    fun deleteLoggedSet(set: LoggedSetEntity) {
        viewModelScope.launch {
            repository.deleteLoggedSet(set)
            showToast("Deleted ${set.exerciseName} Set ${set.setNumber}")
        }
    }

    fun resetTodayWorkout() {
        val snap = uiState.value
        val day = snap.activeDay ?: return
        viewModelScope.launch {
            repository.resetDayWorkout(snap.todayDateIso, day.id)
            timerController.skipRestTimer()
            selectionState.update {
                it.copy(
                    selectedExerciseId = snap.exercisesForActiveDay.firstOrNull()?.exercise?.id,
                    weightInput = null,
                    repsInput = null,
                    prefillKey = null
                )
            }
            showToast("Reset ${day.name} for today")
        }
    }

    // Routine Editor actions
    fun addDay(name: String) {
        viewModelScope.launch {
            val newId = repository.addDay(name)
            repository.setActiveDay(newId)
            showToast("Added \"$name\"")
        }
    }

    fun renameDay(day: WorkoutDayEntity, newName: String) {
        viewModelScope.launch {
            repository.renameDay(day, newName)
        }
    }

    fun deleteDay(day: WorkoutDayEntity) {
        viewModelScope.launch {
            repository.deleteDay(day)
            showToast("Removed \"${day.name}\"")
        }
    }

    fun moveDay(dayId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveDay(dayId, moveUp)
        }
    }

    fun addExercise(
        dayId: Long,
        name: String,
        category: ExerciseCategory,
        targetSets: Int,
        repRange: String,
        restSeconds: Int
    ) {
        viewModelScope.launch {
            repository.addExercise(dayId, name, category, targetSets, repRange, restSeconds)
            showToast("Added \"$name\"")
        }
    }

    fun updateExercise(exercise: ExerciseTemplateEntity) {
        viewModelScope.launch {
            repository.updateExercise(exercise)
            showToast("Saved \"${exercise.name}\"")
        }
    }

    fun deleteExercise(exercise: ExerciseTemplateEntity) {
        viewModelScope.launch {
            repository.deleteExercise(exercise)
            showToast("Deleted \"${exercise.name}\"")
        }
    }

    fun moveExercise(dayId: Long, exerciseId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveExercise(dayId, exerciseId, moveUp)
        }
    }

    // Summary & Backup
    fun buildTodaySummaryText(): String {
        val snap = uiState.value
        return WorkoutSummaryFormatter.formatSessionSummary(
            dateIso = snap.todayDateIso,
            dayName = snap.activeDay?.name ?: "Workout",
            bodyWeightKg = snap.profile.bodyWeightKg,
            sets = snap.todaySets
        )
    }

    fun buildSessionSummaryText(item: SessionHistoryItem): String {
        return WorkoutSummaryFormatter.formatSessionSummary(
            dateIso = item.session.dateIso,
            dayName = item.session.dayNameSnapshot,
            bodyWeightKg = item.session.bodyWeightKgSnapshot,
            sets = item.sets
        )
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { summary ->
                    selectionState.update {
                        LocalSelectionState(toastMessage = "Imported ${summary.daysCount} days & ${summary.setsCount} sets")
                    }
                }
                .onFailure { err ->
                    showToast("Import failed: ${err.localizedMessage ?: "Invalid JSON"}")
                }
        }
    }

    fun showToast(message: String) {
        selectionState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        selectionState.update { it.copy(toastMessage = null) }
    }

    private data class DbSnapshot(
        val profile: UserProfileEntity,
        val days: List<WorkoutDayEntity>,
        val exercises: List<ExerciseTemplateEntity>,
        val sessions: List<WorkoutSessionEntity>,
        val sets: List<LoggedSetEntity>
    )
}
