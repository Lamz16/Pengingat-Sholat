package com.example.data.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.domain.model.ReminderType
import com.example.domain.usecase.RescheduleAllUpcomingAlarmsUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PRAYER_ALARM_TRIGGER) return

        val payload = AlarmTriggerPayload.fromIntent(intent)
        if (payload == null) {
            Log.w(TAG, "Received alarm broadcast with missing payload.")
            return
        }

        Log.d(TAG, "Alarm triggered for ${payload.prayerName} (${payload.reminderType})")

        when (payload.reminderType) {
            ReminderType.RING -> {
                val serviceIntent = AlarmRingService.createStartIntent(context, payload)
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            ReminderType.SILENT -> {
                notificationHelper.showSilentPrayerNotification(payload)
            }
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                rescheduleAllUpcomingAlarmsUseCase()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to reschedule upcoming alarms after trigger", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        const val ACTION_PRAYER_ALARM_TRIGGER = "com.example.action.PRAYER_ALARM_TRIGGER"
    }
}
