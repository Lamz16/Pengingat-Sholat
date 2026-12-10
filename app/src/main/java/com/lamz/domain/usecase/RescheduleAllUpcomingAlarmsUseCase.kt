package com.lamz.domain.usecase

import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerName
import com.lamz.domain.model.ScheduledPrayerAlarm
import com.lamz.domain.repository.AlarmScheduler
import com.lamz.domain.repository.LocationRepository
import com.lamz.domain.repository.PrayerRepository
import java.time.ZonedDateTime
import javax.inject.Inject

data class RescheduleResult(
    val scheduledAlarms: List<ScheduledPrayerAlarm>,
    val exactAlarmPermissionGranted: Boolean,
)

class RescheduleAllUpcomingAlarmsUseCase @Inject constructor(
    private val prayerRepository: PrayerRepository,
    private val locationRepository: LocationRepository,
    private val alarmScheduler: AlarmScheduler,
) {
    suspend operator fun invoke(
        now: ZonedDateTime = ZonedDateTime.now(),
    ): RescheduleResult {
        prayerRepository.ensureDefaultAlarmConfigs()
        val configsByPrayer = prayerRepository.getAllAlarmConfigs().associateBy { it.prayerName }
        val location = locationRepository.getSavedLocation()
        val today = now.toLocalDate()
        val upcomingSchedules = prayerRepository
            .getSchedulesInRange(startDate = today, endDate = today.plusDays(LOOKAHEAD_DAYS))
            .sortedBy { it.date }

        alarmScheduler.cancelAllPrayerAlarms()

        val canScheduleExact = alarmScheduler.canScheduleExactAlarms()
        if (upcomingSchedules.isEmpty()) {
            return RescheduleResult(
                scheduledAlarms = emptyList(),
                exactAlarmPermissionGranted = canScheduleExact,
            )
        }

        val nowMillis = now.toInstant().toEpochMilli()
        val scheduledAlarms = mutableListOf<ScheduledPrayerAlarm>()

        for (prayerName in PrayerName.entries) {
            val config = (configsByPrayer[prayerName] ?: PrayerAlarmConfig.defaultFor(prayerName))
                .normalized()

            if (!config.isEnabled) {
                alarmScheduler.cancelAlarm(prayerName.alarmId)
                continue
            }

            val nextOccurrence = upcomingSchedules.firstNotNullOfOrNull { schedule ->
                val prayerTime = schedule.timeFor(prayerName)
                val prayerDateTime = schedule.date.atTime(prayerTime).atZone(now.zone)
                val triggerDateTime = prayerDateTime.minusMinutes(config.offsetMinutesBefore.toLong())
                val triggerEpochMillis = triggerDateTime.toInstant().toEpochMilli()

                if (triggerEpochMillis > nowMillis) {
                    ScheduledPrayerAlarm(
                        alarmId = prayerName.alarmId,
                        prayerName = prayerName,
                        prayerDate = schedule.date,
                        prayerTime = prayerTime,
                        triggerAtEpochMillis = triggerEpochMillis,
                        offsetMinutesBefore = config.offsetMinutesBefore,
                        reminderType = config.reminderType,
                        locationLabel = location?.displayLabel
                            ?: "${schedule.city}, ${schedule.province}",
                        ringtoneUri = config.ringtoneUri,
                    )
                } else {
                    null
                }
            }

            if (nextOccurrence != null) {
                val scheduled = alarmScheduler.scheduleAlarm(nextOccurrence)
                if (scheduled) {
                    scheduledAlarms += nextOccurrence
                }
            }
        }

        return RescheduleResult(
            scheduledAlarms = scheduledAlarms,
            exactAlarmPermissionGranted = canScheduleExact,
        )
    }

    companion object {
        private const val LOOKAHEAD_DAYS = 2L
    }
}
