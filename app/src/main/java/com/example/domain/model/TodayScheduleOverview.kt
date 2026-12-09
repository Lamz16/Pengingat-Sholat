package com.example.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class PrayerScheduleItem(
    val prayerTime: PrayerTime,
    val alarmConfig: PrayerAlarmConfig,
    val triggerTime: LocalTime,
    val isPassed: Boolean,
    val isNext: Boolean,
)

data class TodayScheduleOverview(
    val date: LocalDate,
    val location: UserLocation?,
    val schedule: DailyPrayerSchedule?,
    val items: List<PrayerScheduleItem>,
    val nextPrayer: PrayerScheduleItem?,
)
