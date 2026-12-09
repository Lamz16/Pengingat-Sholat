package com.lamz.domain.repository

import com.lamz.domain.model.PrayerName
import com.lamz.domain.model.ScheduledPrayerAlarm

interface AlarmScheduler {
    fun scheduleAlarm(alarm: ScheduledPrayerAlarm): Boolean

    fun cancelAlarm(alarmId: Int)

    fun cancelAllPrayerAlarms(prayerNames: List<PrayerName> = PrayerName.entries)

    fun canScheduleExactAlarms(): Boolean
}
