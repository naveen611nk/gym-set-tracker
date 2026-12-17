package com.gymsettracker.app.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager

class RestTimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val expectedEndMs = intent.getLongExtra(RestTimerService.EXTRA_END_ELAPSED_MS, -1L)
        val exerciseName = intent.getStringExtra(RestTimerService.EXTRA_EXERCISE_NAME).orEmpty()
        val nextPrompt = intent.getStringExtra(RestTimerService.EXTRA_NEXT_PROMPT).orEmpty()

        if (!RestTimerBus.claimCompletionFor(expectedEndMs)) {
            return
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = pm?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "gymsettracker:rest_alert"
        )?.apply {
            acquire(5_000L)
        }

        try {
            RestTimerBus.update(
                RestTimerState(
                    isRunning = false,
                    totalSeconds = 0,
                    remainingSeconds = 0,
                    endElapsedRealtimeMs = 0L,
                    exerciseName = exerciseName,
                    nextPrompt = nextPrompt,
                    justCompletedLabel = "Rest complete — Ready for $exerciseName"
                )
            )
            RestTimerAlertHelper.showCompletionAlert(context, exerciseName, nextPrompt)
            context.stopService(Intent(context, RestTimerService::class.java))
        } finally {
            if (wakeLock?.isHeld == true) {
                runCatching { wakeLock.release() }
            }
        }
    }
}
