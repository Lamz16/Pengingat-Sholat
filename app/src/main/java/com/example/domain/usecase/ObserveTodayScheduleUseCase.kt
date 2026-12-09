package com.example.domain.usecase

import com.example.domain.model.PrayerAlarmConfig
import com.example.domain.model.PrayerScheduleItem
import com.example.domain.model.TodayScheduleOverview
import com.example.domain.repository.LocationRepository
import com.example.domain.repository.PrayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

class ObserveTodayScheduleUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
) {
    operator fun invoke(
        date: LocalDate = LocalDate.now(),
        currentTimeProvider: () -> LocalTime = { LocalTime.now() },
    ): Flow<TodayScheduleOverview> {
        return combine(
            locationRepository.observeSavedLocation(),
            prayerRepository.observeScheduleByDate(date),
            prayerRepository.observeAllAlarmConfigs(),
        ) { location, schedule, alarmConfigs ->
            val configMap = alarmConfigs.associateBy { it.prayerName }
            val nowTime = currentTimeProvider()

            val rawItems = schedule?.mainPrayers().orEmpty().map { prayerTime ->
                val config = (configMap[prayerTime.prayerName]
                    ?: PrayerAlarmConfig.defaultFor(prayerTime.prayerName)).normalized()
                val triggerTime = prayerTime.time.minusMinutes(config.offsetMinutesBefore.toLong())
                val isPassed = prayerTime.time.isBefore(nowTime)
                PrayerScheduleItem(
                    prayerTime = prayerTime,
                    alarmConfig = config,
                    triggerTime = triggerTime,
                    isPassed = isPassed,
                    isNext = false,
                )
            }

            val nextPrayerName = rawItems.firstOrNull { !it.isPassed }?.prayerTime?.prayerName
            val finalItems = rawItems.map { item ->
                item.copy(isNext = item.prayerTime.prayerName == nextPrayerName)
            }

            TodayScheduleOverview(
                date = date,
                location = location,
                schedule = schedule,
                items = finalItems,
                nextPrayer = finalItems.firstOrNull { it.isNext },
            )
        }
    }
}
