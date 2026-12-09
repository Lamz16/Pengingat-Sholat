package com.lamz.domain.usecase

import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import com.lamz.domain.repository.LocationRepository
import com.lamz.domain.repository.PrayerRepository
import java.time.YearMonth
import java.time.ZonedDateTime
import javax.inject.Inject

class SyncUpcomingSchedulesUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
    private val rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase,
) {
    suspend operator fun invoke(
        now: ZonedDateTime = ZonedDateTime.now(),
    ): AppResult<RescheduleResult, AppError> {
        val location = locationRepository.getSavedLocation()
            ?: return AppResult.Error(AppError.LocationNotConfigured)

        val today = now.toLocalDate()
        val currentMonthResult = prayerRepository.syncMonthlySchedule(
            province = location.province,
            city = location.city,
            month = today.monthValue,
            year = today.year,
        )

        val shouldSyncNextMonth =
            today.dayOfMonth >= today.lengthOfMonth() - END_OF_MONTH_PREFETCH_DAYS
        val nextMonthResult = if (shouldSyncNextMonth) {
            val nextMonth = YearMonth.from(today).plusMonths(1)
            prayerRepository.syncMonthlySchedule(
                province = location.province,
                city = location.city,
                month = nextMonth.monthValue,
                year = nextMonth.year,
            )
        } else {
            null
        }

        val rescheduleResult = rescheduleAllUpcomingAlarmsUseCase(now)

        if (currentMonthResult is AppResult.Error) {
            return currentMonthResult
        }
        if (nextMonthResult is AppResult.Error) {
            return nextMonthResult
        }

        return AppResult.Success(rescheduleResult)
    }

    companion object {
        private const val END_OF_MONTH_PREFETCH_DAYS = 5
    }
}
