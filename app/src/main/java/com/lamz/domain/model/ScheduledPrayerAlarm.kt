package com.lamz.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class ScheduledPrayerAlarm(
    val alarmId: Int,
    val prayerName: PrayerName,
    val prayerDate: LocalDate,
    val prayerTime: LocalTime,
    val triggerAtEpochMillis: Long,
    val offsetMinutesBefore: Int,
    val reminderType: ReminderType,
    val locationLabel: String,
    val ringtoneUri: String? = null,
)
