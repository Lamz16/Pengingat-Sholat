package com.lamz.data.system

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.util.Log
import com.lamz.BuildConfig
import com.lamz.di.ApplicationScope
import com.lamz.domain.repository.ScheduleSyncScheduler
import com.lamz.domain.usecase.RescheduleAllUpcomingAlarmsUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase

    @Inject
    lateinit var scheduleSyncScheduler: ScheduleSyncScheduler

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        if (userManager != null && !userManager.isUserUnlocked) {
            if (BuildConfig.DEBUG) {
                Log.d(
                    TAG,
                    "Device still in Direct Boot locked state for action=$action; awaiting BOOT_COMPLETED after unlock.",
                )
            }
            return
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Rescheduling prayer alarms after system event: $action")
        }
        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                val result = rescheduleAllUpcomingAlarmsUseCase()
                scheduleSyncScheduler.scheduleDailyNightSync()
                if (BuildConfig.DEBUG) {
                    Log.d(
                        TAG,
                        "Rescheduled ${result.scheduledAlarms.size} prayer alarms (exactPermission=${result.exactAlarmPermissionGranted})",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error rescheduling alarms on $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootCompletedReceiver"

        private val SUPPORTED_ACTIONS: Set<String> = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
