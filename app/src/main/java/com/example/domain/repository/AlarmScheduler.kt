package com.example.domain.repository

import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduledPrayerAlarm

interface AlarmScheduler {
    fun scheduleAlarm(alarm: ScheduledPrayerAlarm): Boolean

    fun cancelAlarm(alarmId: Int)

    fun cancelAllPrayerAlarms(prayerNames: List<PrayerName> = PrayerName.entries)

    fun canScheduleExactAlarms(): Boolean
}
