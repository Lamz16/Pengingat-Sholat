package com.lamz.data.system

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lamz.MainActivity
import com.lamz.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notificationManager: NotificationManager,
) {

    fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val ringChannel = NotificationChannel(
            CHANNEL_ALARM_RING_ID,
            context.getString(R.string.channel_alarm_ring_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_alarm_ring_desc)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            // Audio and vibration are managed directly by AlarmRingService via USAGE_ALARM
            setSound(null, null)
            enableVibration(false)
            setShowBadge(true)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_ALARM_SILENT_ID,
            context.getString(R.string.channel_alarm_silent_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_alarm_silent_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
            setShowBadge(true)
        }

        notificationManager.createNotificationChannels(listOf(ringChannel, silentChannel))
    }

    fun buildAlarmRingNotification(
        payload: AlarmTriggerPayload,
        fullScreenPendingIntent: PendingIntent,
        dismissPendingIntent: PendingIntent,
    ): Notification {
        ensureNotificationChannels()

        val title = formatTitle(payload)
        val subtitle = formatSubtitle(payload)

        return NotificationCompat.Builder(context, CHANNEL_ALARM_RING_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(payload.locationLabel.ifBlank { null })
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(
                0,
                context.getString(R.string.alarm_dismiss_button),
                dismissPendingIntent,
            )
            .build()
    }

    fun showSilentPrayerNotification(payload: AlarmTriggerPayload) {
        ensureNotificationChannels()
        if (!canPostNotifications()) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            SILENT_NOTIFICATION_REQUEST_BASE + payload.alarmId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM_SILENT_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(formatTitle(payload))
            .setContentText(formatSubtitle(payload))
            .setSubText(payload.locationLabel.ifBlank { null })
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        notificationManager.notify(
            SILENT_NOTIFICATION_ID_BASE + payload.alarmId,
            notification,
        )
    }

    fun formatTitle(payload: AlarmTriggerPayload): String {
        val prayerDisplay = payload.prayerName.displayName
        return if (payload.offsetMinutesBefore > 0) {
            context.getString(
                R.string.alarm_title_before,
                prayerDisplay,
                payload.offsetMinutesBefore,
            )
        } else {
            context.getString(R.string.alarm_title_exact, prayerDisplay)
        }
    }

    fun formatSubtitle(payload: AlarmTriggerPayload): String {
        val prayerDisplay = payload.prayerName.displayName
        return if (payload.offsetMinutesBefore > 0) {
            context.getString(
                R.string.alarm_subtitle_before,
                payload.offsetMinutesBefore,
                prayerDisplay,
                payload.prayerTimeFormatted,
            )
        } else {
            context.getString(
                R.string.alarm_subtitle_exact,
                prayerDisplay,
                payload.prayerTimeFormatted,
            )
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val CHANNEL_ALARM_RING_ID = "prayer_alarm_ring_v1"
        const val CHANNEL_ALARM_SILENT_ID = "prayer_alarm_silent_v1"
        const val ALARM_FOREGROUND_NOTIFICATION_ID = 9001
        private const val SILENT_NOTIFICATION_ID_BASE = 20_000
        private const val SILENT_NOTIFICATION_REQUEST_BASE = 30_000
    }
}
