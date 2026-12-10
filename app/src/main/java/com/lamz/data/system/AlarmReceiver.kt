package com.lamz.data.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.lamz.BuildConfig
import com.lamz.di.ApplicationScope
import com.lamz.domain.model.ReminderType
import com.lamz.domain.usecase.RescheduleAllUpcomingAlarmsUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PRAYER_ALARM_TRIGGER) return

        val payload = AlarmTriggerPayload.fromIntent(intent)
        if (payload == null) {
            Log.w(TAG, "Received alarm broadcast with missing payload.")
            return
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Alarm triggered for ${payload.prayerName} (${payload.reminderType})")
        }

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
        applicationScope.launch {
            try {
                rescheduleAllUpcomingAlarmsUseCase()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to reschedule upcoming alarms after trigger", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        val ACTION_PRAYER_ALARM_TRIGGER =
            "${BuildConfig.APPLICATION_ID}.action.PRAYER_ALARM_TRIGGER"
    }
}
