package com.gymsettracker.app

import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.data.local.WorkoutSessionEntity
import com.gymsettracker.app.domain.WorkoutSummaryFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutSummaryFormatterTest {

    @Test
    fun formatsWorkoutSummaryWithTotalVolumeAndBullets() {
        val sets = listOf(
            LoggedSetEntity(
                id = 1L,
                sessionId = 1L,
                exerciseTemplateId = 9L,
                exerciseName = "Lat pulldown",
                category = ExerciseCategory.COMPOUND,
                setNumber = 1,
                weightKg = 25.0,
                reps = 12,
                loggedAtMillis = 1000L
            ),
            LoggedSetEntity(
                id = 2L,
                sessionId = 1L,
                exerciseTemplateId = 11L,
                exerciseName = "DB biceps curl",
                category = ExerciseCategory.ISOLATION,
                setNumber = 1,
                weightKg = 10.0,
                reps = 10,
                loggedAtMillis = 2000L
            )
        )

        val summary = WorkoutSummaryFormatter.formatSessionSummary(
            dateIso = "2026-12-17",
            dayName = "Wednesday – Back + Biceps",
            bodyWeightKg = 73.0,
            sets = sets
        )

        assertTrue(summary.contains("• Date: 2026-12-17"))
        assertTrue(summary.contains("• Day: Wednesday – Back + Biceps"))
        assertTrue(summary.contains("• Body Weight: 73 kg"))
        assertTrue(summary.contains("• Total Volume: 400 kg"))
        assertTrue(summary.contains("• Lat pulldown · Set 1 — 25 kg × 12"))
    }

    @Test
    fun computesHeaviestAndBestVolumePrs() {
        val sessions = mapOf(
            1L to WorkoutSessionEntity(1L, "2026-12-10", 3L, "Wednesday", 73.0, 100L, 100L),
            2L to WorkoutSessionEntity(2L, "2026-12-17", 3L, "Wednesday", 73.0, 200L, 200L)
        )
        val sets = listOf(
            LoggedSetEntity(1L, 1L, 9L, "Lat pulldown", ExerciseCategory.COMPOUND, 1, 25.0, 12, 100L),
            LoggedSetEntity(2L, 2L, 9L, "Lat pulldown", ExerciseCategory.COMPOUND, 1, 27.5, 10, 200L)
        )

        val prs = WorkoutSummaryFormatter.computePersonalRecords(sets, sessions)
        assertEquals(1, prs.size)
        assertEquals(27.5, prs[0].heaviestWeightKg, 0.001)
        assertEquals("2026-12-17", prs[0].heaviestDateIso)
        assertEquals(300.0, prs[0].bestSetVolumeKg, 0.001)
        assertEquals("2026-12-10", prs[0].bestVolumeDateIso)
    }
}
