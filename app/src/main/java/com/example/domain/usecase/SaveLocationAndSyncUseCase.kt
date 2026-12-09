package com.example.domain.usecase

import com.example.domain.model.UserLocation
import com.example.domain.repository.LocationRepository
import com.example.domain.repository.PrayerRepository
import com.example.domain.repository.ScheduleSyncScheduler
import java.time.YearMonth
import java.time.ZonedDateTime
import javax.inject.Inject

class SaveLocationAndSyncUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
    private val rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase,
    private val scheduleSyncScheduler: ScheduleSyncScheduler,
) {
    suspend operator fun invoke(
        province: String,
        city: String,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Result<RescheduleResult> {
        val cleanProvince = province.trim()
        val cleanCity = city.trim()
        if (cleanProvince.isBlank() || cleanCity.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Provinsi dan Kabupaten/Kota harus dipilih."),
            )
        }

        val today = now.toLocalDate()
        val currentMonthResult = prayerRepository.syncMonthlySchedule(
            province = cleanProvince,
            city = cleanCity,
            month = today.monthValue,
            year = today.year,
        )

        if (currentMonthResult.isFailure) {
            return Result.failure(
                currentMonthResult.exceptionOrNull()
                    ?: IllegalStateException("Gagal menyinkronkan jadwal sholat bulan ini."),
            )
        }

        prayerRepository.deleteSchedulesOutsideLocation(
            province = cleanProvince,
            city = cleanCity,
        )

        val shouldPrefetchNextMonth =
            today.dayOfMonth >= today.lengthOfMonth() - END_OF_MONTH_PREFETCH_DAYS
        if (shouldPrefetchNextMonth) {
            val nextMonth = YearMonth.from(today).plusMonths(1)
            prayerRepository.syncMonthlySchedule(
                province = cleanProvince,
                city = cleanCity,
                month = nextMonth.monthValue,
                year = nextMonth.year,
            )
        }

        locationRepository.saveLocation(
            UserLocation(province = cleanProvince, city = cleanCity),
        )
        prayerRepository.ensureDefaultAlarmConfigs()

        val rescheduleResult = rescheduleAllUpcomingAlarmsUseCase(now)
        scheduleSyncScheduler.scheduleDailyNightSync()

        return Result.success(rescheduleResult)
    }

    companion object {
        private const val END_OF_MONTH_PREFETCH_DAYS = 5
    }
}
