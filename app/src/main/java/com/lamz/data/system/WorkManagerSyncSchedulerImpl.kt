package com.lamz.data.system

import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.lamz.BuildConfig
import com.lamz.domain.repository.ScheduleSyncScheduler
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerSyncSchedulerImpl @Inject constructor(
    private val workManager: WorkManager,
) : ScheduleSyncScheduler {

    override fun scheduleDailyNightSync() {
        val initialDelayMillis = computeDelayUntilNextNightWindowMillis(ZonedDateTime.now())

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        // Target is 21:25 with 20-minute flex window => runs strictly between 21:05 and 21:25 local time
        val periodicRequest = PeriodicWorkRequestBuilder<SyncPrayerScheduleWorker>(
            repeatInterval = 24L,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = FLEX_WINDOW_MINUTES,
            flexTimeIntervalUnit = TimeUnit.MINUTES,
        )
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_DELAY_MINUTES,
                TimeUnit.MINUTES,
            )
            .addTag(TAG_DAILY_PRAYER_SYNC)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_DAILY_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest,
        )

        if (BuildConfig.DEBUG) {
            Log.d(
                TAG,
                "Scheduled daily prayer sync (>21:00) with initialDelay=${initialDelayMillis / 60_000L} min",
            )
        }
    }

    override fun enqueueOneTimeImmediateSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val oneTimeRequest = OneTimeWorkRequestBuilder<SyncPrayerScheduleWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_DELAY_MINUTES,
                TimeUnit.MINUTES,
            )
            .addTag(TAG_IMMEDIATE_PRAYER_SYNC)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_IMMEDIATE_SYNC_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest,
        )
    }

    override fun cancelDailySync() {
        workManager.cancelUniqueWork(UNIQUE_DAILY_SYNC_WORK_NAME)
    }

    internal fun computeDelayUntilNextNightWindowMillis(now: ZonedDateTime): Long {
        var nextTarget = now
            .withHour(TARGET_HOUR_LOCAL)
            .withMinute(TARGET_MINUTE_LOCAL)
            .withSecond(0)
            .withNano(0)

        if (!nextTarget.isAfter(now)) {
            nextTarget = nextTarget.plusDays(1)
        }

        return Duration.between(now, nextTarget).toMillis().coerceAtLeast(MIN_DELAY_MILLIS)
    }

    companion object {
        private const val TAG = "WorkManagerSyncScheduler"
        const val UNIQUE_DAILY_SYNC_WORK_NAME = "pengingat_sholat_daily_night_sync"
        const val UNIQUE_IMMEDIATE_SYNC_WORK_NAME = "pengingat_sholat_immediate_sync"
        private const val TAG_DAILY_PRAYER_SYNC = "daily_prayer_sync"
        private const val TAG_IMMEDIATE_PRAYER_SYNC = "immediate_prayer_sync"

        private const val TARGET_HOUR_LOCAL = 21
        private const val TARGET_MINUTE_LOCAL = 25
        private const val FLEX_WINDOW_MINUTES = 20L
        private const val BACKOFF_DELAY_MINUTES = 15L
        private const val MIN_DELAY_MILLIS = 60_000L
    }
}
