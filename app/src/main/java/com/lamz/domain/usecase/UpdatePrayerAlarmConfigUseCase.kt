package com.lamz.domain.usecase

import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.repository.PrayerRepository
import java.time.ZonedDateTime
import javax.inject.Inject

class UpdatePrayerAlarmConfigUseCase @Inject constructor(
    private val prayerRepository: PrayerRepository,
    private val rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase,
) {
    suspend operator fun invoke(
        config: PrayerAlarmConfig,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): RescheduleResult {
        val normalizedConfig = config.normalized()
        prayerRepository.upsertAlarmConfig(normalizedConfig)
        return rescheduleAllUpcomingAlarmsUseCase(now)
    }
}
