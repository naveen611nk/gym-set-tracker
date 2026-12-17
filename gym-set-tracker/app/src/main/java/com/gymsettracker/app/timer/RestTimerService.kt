package com.gymsettracker.app.timer

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RestTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private var endElapsedRealtimeMs: Long = 0L
    private var totalSeconds: Int = 0
    private var exerciseName: String = ""
    private var nextPrompt: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val duration = intent.getIntExtra(EXTRA_DURATION_SECONDS, 90).coerceAtLeast(1)
                exerciseName = intent.getStringExtra(EXTRA_EXERCISE_NAME).orEmpty()
                nextPrompt = intent.getStringExtra(EXTRA_NEXT_PROMPT).orEmpty()

                totalSeconds = duration
                endElapsedRealtimeMs = SystemClock.elapsedRealtime() + duration * 1000L
                RestTimerBus.resetCompletionGuard()

                startForegroundWithNotification(duration)
                scheduleBackupAlarm()
                startTicker()
            }

            ACTION_ADJUST -> {
                val deltaSeconds = intent.getIntExtra(EXTRA_DELTA_SECONDS, 0)
                if (endElapsedRealtimeMs > 0L) {
                    endElapsedRealtimeMs += deltaSeconds * 1000L
                    val remaining = remainingSecondsNow()
                    if (remaining <= 0) {
                        completeTimer()
                    } else {
                        totalSeconds = maxOf(totalSeconds, remaining)
                        scheduleBackupAlarm()
                        publishAndNotify(remaining)
                    }
                } else {
                    stopSelf()
                }
            }

            ACTION_SKIP -> {
                cancelBackupAlarm()
                tickerJob?.cancel()
                endElapsedRealtimeMs = 0L
                RestTimerBus.update(RestTimerState(isRunning = false))
                stopForegroundAndService()
            }
        }
        return START_NOT_STICKY
    }

    private fun remainingSecondsNow(): Int {
        val diffMs = endElapsedRealtimeMs - SystemClock.elapsedRealtime()
        return if (diffMs <= 0L) 0 else ((diffMs + 999L) / 1000L).toInt()
    }

    private fun startForegroundWithNotification(remainingSeconds: Int) {
        val notification = RestTimerAlertHelper.buildOngoingNotification(
            context = this,
            remainingSeconds = remainingSeconds,
            exerciseName = exerciseName,
            nextPrompt = nextPrompt
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                RestTimerAlertHelper.NOTIFICATION_ID_ONGOING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(RestTimerAlertHelper.NOTIFICATION_ID_ONGOING, notification)
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            var lastReported = -1
            while (isActive) {
                val remaining = remainingSecondsNow()
                if (remaining <= 0) {
                    completeTimer()
                    break
                }
                if (remaining != lastReported) {
                    lastReported = remaining
                    publishAndNotify(remaining)
                }
                delay(300L)
            }
        }
    }

    private fun publishAndNotify(remainingSeconds: Int) {
        RestTimerBus.update(
            RestTimerState(
                isRunning = true,
                totalSeconds = totalSeconds,
                remainingSeconds = remainingSeconds,
                endElapsedRealtimeMs = endElapsedRealtimeMs,
                exerciseName = exerciseName,
                nextPrompt = nextPrompt,
                justCompletedLabel = null
            )
        )
        val notification = RestTimerAlertHelper.buildOngoingNotification(
            context = this,
            remainingSeconds = remainingSeconds,
            exerciseName = exerciseName,
            nextPrompt = nextPrompt
        )
        getSystemService(NotificationManager::class.java)
            ?.notify(RestTimerAlertHelper.NOTIFICATION_ID_ONGOING, notification)
    }

    private fun completeTimer() {
        tickerJob?.cancel()
        val capturedEnd = endElapsedRealtimeMs
        cancelBackupAlarm()
        endElapsedRealtimeMs = 0L

        if (RestTimerBus.claimCompletionFor(capturedEnd)) {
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
            RestTimerAlertHelper.showCompletionAlert(this, exerciseName, nextPrompt)
        }
        stopForegroundAndService()
    }

    private fun scheduleBackupAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent()
        alarmManager.cancel(pendingIntent)

        val triggerAt = endElapsedRealtimeMs
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    private fun cancelBackupAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent())
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(this, RestTimerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_END_ELAPSED_MS, endElapsedRealtimeMs)
            putExtra(EXTRA_EXERCISE_NAME, exerciseName)
            putExtra(EXTRA_NEXT_PROMPT, nextPrompt)
        }
        return PendingIntent.getBroadcast(
            this,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopForegroundAndService() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.gymsettracker.app.timer.START"
        const val ACTION_ADJUST = "com.gymsettracker.app.timer.ADJUST"
        const val ACTION_SKIP = "com.gymsettracker.app.timer.SKIP"

        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_DELTA_SECONDS = "extra_delta_seconds"
        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"
        const val EXTRA_NEXT_PROMPT = "extra_next_prompt"
        const val EXTRA_END_ELAPSED_MS = "extra_end_elapsed_ms"

        private const val ALARM_REQUEST_CODE = 4201
    }
}
