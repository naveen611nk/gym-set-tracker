package com.gymsettracker.app.domain

import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.data.local.WorkoutSessionEntity

data class ExercisePrSummary(
    val exerciseName: String,
    val category: ExerciseCategory,
    val heaviestWeightKg: Double,
    val heaviestWeightReps: Int,
    val heaviestDateIso: String,
    val bestSetVolumeKg: Double,
    val bestVolumeWeightKg: Double,
    val bestVolumeReps: Int,
    val bestVolumeDateIso: String,
    val totalSetsLogged: Int
)

object WorkoutSummaryFormatter {

    fun calculateTotalVolumeKg(sets: List<LoggedSetEntity>): Double =
        sets.sumOf { it.weightKg * it.reps }

    fun formatSessionSummary(
        dateIso: String,
        dayName: String,
        bodyWeightKg: Double,
        sets: List<LoggedSetEntity>
    ): String {
        val totalVolume = calculateTotalVolumeKg(sets)
        return buildString {
            appendLine("Gym Set Tracker — Workout Summary")
            appendLine("• Date: $dateIso")
            appendLine("• Day: $dayName")
            appendLine("• Body Weight: ${OverloadAdvisor.formatWeight(bodyWeightKg)} kg")
            appendLine("• Total Sets: ${sets.size}")
            appendLine("• Total Volume: ${OverloadAdvisor.formatWeight(totalVolume)} kg")
            if (sets.isNotEmpty()) {
                appendLine()
                appendLine("Sets:")
                sets.sortedBy { it.loggedAtMillis }.forEach { set ->
                    val setVolume = set.weightKg * set.reps
                    appendLine(
                        "• ${set.exerciseName} · Set ${set.setNumber} — " +
                            "${OverloadAdvisor.formatWeight(set.weightKg)} kg × ${set.reps} " +
                            "(${OverloadAdvisor.formatWeight(setVolume)} kg)"
                    )
                }
            }
        }.trimEnd()
    }

    fun computePersonalRecords(
        allSets: List<LoggedSetEntity>,
        sessionsById: Map<Long, WorkoutSessionEntity>
    ): List<ExercisePrSummary> {
        if (allSets.isEmpty()) return emptyList()

        return allSets
            .groupBy { it.exerciseName.trim().lowercase() }
            .values
            .mapNotNull { group ->
                val canonical = group.lastOrNull() ?: return@mapNotNull null
                val heaviest = group.maxWithOrNull(
                    compareBy<LoggedSetEntity> { it.weightKg }
                        .thenBy { it.reps }
                        .thenBy { it.loggedAtMillis }
                ) ?: return@mapNotNull null

                val bestVol = group.maxWithOrNull(
                    compareBy<LoggedSetEntity> { it.weightKg * it.reps }
                        .thenBy { it.weightKg }
                        .thenBy { it.loggedAtMillis }
                ) ?: return@mapNotNull null

                ExercisePrSummary(
                    exerciseName = canonical.exerciseName,
                    category = canonical.category,
                    heaviestWeightKg = heaviest.weightKg,
                    heaviestWeightReps = heaviest.reps,
                    heaviestDateIso = sessionsById[heaviest.sessionId]?.dateIso ?: "—",
                    bestSetVolumeKg = bestVol.weightKg * bestVol.reps,
                    bestVolumeWeightKg = bestVol.weightKg,
                    bestVolumeReps = bestVol.reps,
                    bestVolumeDateIso = sessionsById[bestVol.sessionId]?.dateIso ?: "—",
                    totalSetsLogged = group.size
                )
            }
            .sortedByDescending { it.heaviestWeightKg }
    }
}
