package com.gymsettracker.app.domain

import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.ExerciseTemplateEntity
import com.gymsettracker.app.data.local.LoggedSetEntity
import java.util.Locale
import kotlin.math.abs

data class ExercisePreFill(
    val weightKg: Double,
    val reps: Int,
    val overloadHint: String?
)

object OverloadAdvisor {

    fun parseRepRange(repRange: String): Pair<Int, Int> {
        val numbers = Regex("\\d+").findAll(repRange)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
        return when {
            numbers.isEmpty() -> 10 to 12
            numbers.size == 1 -> numbers[0] to numbers[0]
            else -> numbers[0] to maxOf(numbers[0], numbers[1])
        }
    }

    fun formatWeight(weightKg: Double): String {
        val rounded = (weightKg * 10.0).toLong() / 10.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 0.001) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun computePreFillAndHint(
        exercise: ExerciseTemplateEntity,
        todaySetsForExercise: List<LoggedSetEntity>,
        previousSessionSetsForExercise: List<LoggedSetEntity>
    ): ExercisePreFill {
        val (minTarget, maxTarget) = parseRepRange(exercise.repRange)

        // Pre-fill prioritizes today's most recent set for continuity, else latest set from previous session
        val prefillSource = todaySetsForExercise.maxByOrNull { it.loggedAtMillis }
            ?: previousSessionSetsForExercise.maxByOrNull { it.loggedAtMillis }

        val defaultWeight = when (exercise.category) {
            ExerciseCategory.COMPOUND -> 25.0
            ExerciseCategory.ISOLATION -> 10.0
            ExerciseCategory.ABS -> 0.0
        }

        val weightKg = prefillSource?.weightKg ?: defaultWeight
        val reps = prefillSource?.reps ?: minTarget

        // Overload hint is always anchored on the previous session's best set (or last logged set)
        val referenceSet = previousSessionSetsForExercise
            .maxWithOrNull(compareBy<LoggedSetEntity> { it.weightKg }.thenBy { it.reps })
            ?: todaySetsForExercise.maxByOrNull { it.loggedAtMillis }

        val hint = if (referenceSet != null) {
            val weightLabel = formatWeight(referenceSet.weightKg)
            if (referenceSet.reps >= maxTarget) {
                val increment = if (exercise.category == ExerciseCategory.COMPOUND || referenceSet.weightKg >= 20.0) {
                    2.5
                } else {
                    1.0
                }
                val nextWeight = formatWeight(referenceSet.weightKg + increment)
                "Last time: $weightLabel kg × ${referenceSet.reps}. Try $nextWeight kg or +1 rep today"
            } else {
                "Last time: $weightLabel kg × ${referenceSet.reps}. Try $weightLabel kg × ${referenceSet.reps + 1} (+1 rep) today"
            }
        } else {
            null
        }

        return ExercisePreFill(
            weightKg = weightKg,
            reps = reps,
            overloadHint = hint
        )
    }
}
