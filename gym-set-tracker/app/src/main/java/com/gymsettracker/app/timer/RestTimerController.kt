package com.gymsettracker.app.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class RestTimerController(private val appContext: Context) {

    fun startRestTimer(
        durationSeconds: Int,
        exerciseName: String,
        nextPrompt: String
    ) {
        val intent = Intent(appContext, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_START
            putExtra(RestTimerService.EXTRA_DURATION_SECONDS, durationSeconds.coerceAtLeast(5))
            putExtra(RestTimerService.EXTRA_EXERCISE_NAME, exerciseName)
            putExtra(RestTimerService.EXTRA_NEXT_PROMPT, nextPrompt)
        }
        runCatching {
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        if (!RestTimerBus.state.value.isRunning) return
        val intent = Intent(appContext, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_ADJUST
            putExtra(RestTimerService.EXTRA_DELTA_SECONDS, deltaSeconds)
        }
        runCatching {
            appContext.startService(intent)
        }
    }

    fun skipRestTimer() {
        val intent = Intent(appContext, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_SKIP
        }
        runCatching {
            appContext.startService(intent)
        }
        RestTimerBus.update(RestTimerState(isRunning = false))
    }

    fun dismissCompletedBanner() {
        RestTimerBus.clearCompletedBanner()
    }
}
