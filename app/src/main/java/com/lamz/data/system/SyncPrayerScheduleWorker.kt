package com.lamz.data.system

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lamz.BuildConfig
import com.lamz.domain.model.fold
import com.lamz.domain.usecase.SyncUpcomingSchedulesUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncPrayerScheduleWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncUpcomingSchedulesUseCase: SyncUpcomingSchedulesUseCase,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Starting scheduled prayer sync (attempt=${runAttemptCount + 1})")
        }

        val syncResult = syncUpcomingSchedulesUseCase()
        return syncResult.fold(
            onSuccess = { rescheduleResult ->
                if (BuildConfig.DEBUG) {
                    Log.d(
                        TAG,
                        "Prayer sync completed. Rescheduled ${rescheduleResult.scheduledAlarms.size} upcoming alarms.",
                    )
                }
                Result.success()
            },
            onFailure = { error ->
                Log.w(TAG, "Prayer sync failed on attempt=${runAttemptCount + 1}: $error")
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            },
        )
    }

    companion object {
        private const val TAG = "SyncPrayerScheduleWorker"
        private const val MAX_RETRY_ATTEMPTS = 4
    }
}
