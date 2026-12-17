package com.gymsettracker.app.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gymsettracker.app.MainActivity
import com.gymsettracker.app.R
import java.util.Locale

object RestTimerAlertHelper {

    const val CHANNEL_ONGOING = "rest_timer_ongoing"
    const val CHANNEL_COMPLETE = "rest_timer_complete"

    const val NOTIFICATION_ID_ONGOING = 1001
    const val NOTIFICATION_ID_COMPLETE = 1002

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        if (manager.getNotificationChannel(CHANNEL_ONGOING) == null) {
            val ongoingChannel = NotificationChannel(
                CHANNEL_ONGOING,
                "Active Rest Countdown",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the live rest timer countdown between sets"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(ongoingChannel)
        }

        if (manager.getNotificationChannel(CHANNEL_COMPLETE) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val completeChannel = NotificationChannel(
                CHANNEL_COMPLETE,
                "Rest Timer Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts with sound and vibration when rest time finishes"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
                setSound(soundUri, audioAttrs)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(completeChannel)
        }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun buildOngoingNotification(
        context: Context,
        remainingSeconds: Int,
        exerciseName: String,
        nextPrompt: String
    ): Notification {
        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val minus15Intent = PendingIntent.getService(
            context,
            1,
            Intent(context, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_ADJUST
                putExtra(RestTimerService.EXTRA_DELTA_SECONDS, -15)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val plus15Intent = PendingIntent.getService(
            context,
            2,
            Intent(context, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_ADJUST
                putExtra(RestTimerService.EXTRA_DELTA_SECONDS, 15)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = PendingIntent.getService(
            context,
            3,
            Intent(context, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_SKIP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = if (nextPrompt.isNotBlank()) "$exerciseName · $nextPrompt" else exerciseName

        return NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Rest: ${formatDuration(remainingSeconds)}")
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent)
            .addAction(0, "-15s", minus15Intent)
            .addAction(0, "+15s", plus15Intent)
            .addAction(0, "Skip", skipIntent)
            .build()
    }

    fun showCompletionAlert(
        context: Context,
        exerciseName: String,
        nextPrompt: String
    ) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.cancel(NOTIFICATION_ID_ONGOING)

        vibrateAlert(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                playFallbackTone(context)
                return
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (nextPrompt.isNotBlank()) {
            "$nextPrompt ($exerciseName)"
        } else {
            "Ready for your next set of $exerciseName"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Rest complete — Time to lift!")
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        manager?.notify(NOTIFICATION_ID_COMPLETE, notification)
    }

    private fun vibrateAlert(context: Context) {
        runCatching {
            val pattern = longArrayOf(0L, 260L, 120L, 260L)
            val effect = VibrationEffect.createWaveform(pattern, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(effect)
            }
        }
    }

    private fun playFallbackTone(context: Context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.play()
        }
    }
}
