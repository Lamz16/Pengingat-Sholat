package com.example.data.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduledPrayerAlarm
import com.example.domain.repository.AlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmManagerSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
) : AlarmScheduler {

    override fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun scheduleAlarm(alarm: ScheduledPrayerAlarm): Boolean {
        if (!canScheduleExactAlarms()) {
            Log.w(TAG, "Exact alarm permission not granted; cannot schedule ${alarm.prayerName}.")
            return false
        }

        val payload = AlarmTriggerPayload.fromScheduledAlarm(alarm)
        val triggerIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_PRAYER_ALARM_TRIGGER
            payload.writeToIntent(this)
        }

        val operationPendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.alarmId,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_BASE + alarm.alarmId,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val clockInfo = AlarmManager.AlarmClockInfo(
            alarm.triggerAtEpochMillis,
            showPendingIntent,
        )

        return try {
            alarmManager.setAlarmClock(clockInfo, operationPendingIntent)
            Log.d(
                TAG,
                "Scheduled ${alarm.prayerName} (${alarm.reminderType}) at ${alarm.triggerAtEpochMillis}",
            )
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException scheduling exact alarm for ${alarm.prayerName}", e)
            false
        }
    }

    override fun cancelAlarm(alarmId: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_PRAYER_ALARM_TRIGGER
        }
        val existingPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existingPendingIntent != null) {
            alarmManager.cancel(existingPendingIntent)
            existingPendingIntent.cancel()
        }
    }

    override fun cancelAllPrayerAlarms(prayerNames: List<PrayerName>) {
        prayerNames.forEach { prayerName ->
            cancelAlarm(prayerName.alarmId)
        }
    }

    companion object {
        private const val TAG = "AlarmManagerScheduler"
        private const val SHOW_INTENT_REQUEST_BASE = 40_000
    }
}
