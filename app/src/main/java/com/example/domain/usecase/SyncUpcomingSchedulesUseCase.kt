package com.example.domain.usecase

import com.example.domain.repository.LocationRepository
import com.example.domain.repository.PrayerRepository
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
    ): Result<RescheduleResult> {
        val location = locationRepository.getSavedLocation()
            ?: return Result.failure(IllegalStateException("Lokasi belum dikonfigurasi."))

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

        if (currentMonthResult.isFailure) {
            return Result.failure(
                currentMonthResult.exceptionOrNull()
                    ?: IllegalStateException("Gagal memperbarui jadwal bulan ini."),
            )
        }
        if (nextMonthResult != null && nextMonthResult.isFailure) {
            return Result.failure(
                nextMonthResult.exceptionOrNull()
                    ?: IllegalStateException("Gagal memperbarui jadwal bulan berikutnya."),
            )
        }

        return Result.success(rescheduleResult)
    }

    companion object {
        private const val END_OF_MONTH_PREFETCH_DAYS = 5
    }
}
