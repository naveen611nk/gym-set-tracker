package com.gymsettracker.app.timer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RestTimerState(
    val isRunning: Boolean = false,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val endElapsedRealtimeMs: Long = 0L,
    val exerciseName: String = "",
    val nextPrompt: String = "",
    val justCompletedLabel: String? = null
)

object RestTimerBus {
    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    @Volatile
    private var lastCompletedEndElapsedMs: Long = -1L

    fun update(newState: RestTimerState) {
        _state.value = newState
    }

    fun clearCompletedBanner() {
        val current = _state.value
        if (current.justCompletedLabel != null) {
            _state.value = current.copy(justCompletedLabel = null)
        }
    }

    /**
     * Ensures completion sound/notification fires at most once per timer run,
     * whether triggered first by the foreground service ticker or the AlarmManager backup.
     */
    @Synchronized
    fun claimCompletionFor(endElapsedMs: Long): Boolean {
        if (endElapsedMs <= 0L || endElapsedMs == lastCompletedEndElapsedMs) {
            return false
        }
        val current = _state.value
        if (!current.isRunning || current.endElapsedRealtimeMs != endElapsedMs) {
            return false
        }
        lastCompletedEndElapsedMs = endElapsedMs
        return true
    }

    @Synchronized
    fun resetCompletionGuard() {
        lastCompletedEndElapsedMs = -1L
    }
}
