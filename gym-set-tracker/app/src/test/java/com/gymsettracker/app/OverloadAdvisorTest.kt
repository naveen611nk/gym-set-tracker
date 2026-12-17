package com.gymsettracker.app

import com.gymsettracker.app.data.local.ExerciseCategory
import com.gymsettracker.app.data.local.ExerciseTemplateEntity
import com.gymsettracker.app.data.local.LoggedSetEntity
import com.gymsettracker.app.domain.OverloadAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverloadAdvisorTest {

    private val latPulldown = ExerciseTemplateEntity(
        id = 9L,
        dayId = 3L,
        name = "Lat pulldown",
        category = ExerciseCategory.COMPOUND,
        targetSets = 3,
        repRange = "10–12",
        restSeconds = 105,
        sortOrder = 0
    )

    @Test
    fun parseRepRangeHandlesEnDashAndSingleValue() {
        assertEquals(10 to 12, OverloadAdvisor.parseRepRange("10–12"))
        assertEquals(10 to 10, OverloadAdvisor.parseRepRange("10"))
        assertEquals(8 to 12, OverloadAdvisor.parseRepRange("8-12"))
    }

    @Test
    fun suggestWeightIncreaseWhenTopOfRangeReached() {
        val previous = LoggedSetEntity(
            id = 1L,
            sessionId = 1L,
            exerciseTemplateId = 9L,
            exerciseName = "Lat pulldown",
            category = ExerciseCategory.COMPOUND,
            setNumber = 1,
            weightKg = 25.0,
            reps = 12,
            loggedAtMillis = 1000L
        )
        val result = OverloadAdvisor.computePreFillAndHint(
            exercise = latPulldown,
            todaySetsForExercise = emptyList(),
            previousSessionSetsForExercise = listOf(previous)
        )
        assertEquals(25.0, result.weightKg, 0.001)
        assertEquals(12, result.reps)
        assertTrue(result.overloadHint?.contains("27.5 kg") == true)
    }

    @Test
    fun suggestPlusOneRepWhenBelowTopOfRange() {
        val previous = LoggedSetEntity(
            id = 1L,
            sessionId = 1L,
            exerciseTemplateId = 9L,
            exerciseName = "Lat pulldown",
            category = ExerciseCategory.COMPOUND,
            setNumber = 1,
            weightKg = 25.0,
            reps = 10,
            loggedAtMillis = 1000L
        )
        val result = OverloadAdvisor.computePreFillAndHint(
            exercise = latPulldown,
            todaySetsForExercise = emptyList(),
            previousSessionSetsForExercise = listOf(previous)
        )
        assertTrue(result.overloadHint?.contains("11 (+1 rep)") == true)
    }

    @Test
    fun defaultsUsedWhenNoHistoryExists() {
        val result = OverloadAdvisor.computePreFillAndHint(
            exercise = latPulldown,
            todaySetsForExercise = emptyList(),
            previousSessionSetsForExercise = emptyList()
        )
        assertEquals(25.0, result.weightKg, 0.001)
        assertEquals(10, result.reps)
        assertNull(result.overloadHint)
    }
}
