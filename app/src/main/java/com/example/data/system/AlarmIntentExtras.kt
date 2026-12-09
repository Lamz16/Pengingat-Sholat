package com.example.data.system

import android.content.Intent
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderType
import com.example.domain.model.ScheduledPrayerAlarm
import java.time.format.DateTimeFormatter

data class AlarmTriggerPayload(
    val alarmId: Int,
    val prayerName: PrayerName,
    val prayerTimeFormatted: String,
    val offsetMinutesBefore: Int,
    val reminderType: ReminderType,
    val locationLabel: String,
) {
    fun writeToIntent(intent: Intent): Intent = intent.apply {
        putExtra(EXTRA_ALARM_ID, alarmId)
        putExtra(EXTRA_PRAYER_NAME, prayerName.name)
        putExtra(EXTRA_PRAYER_TIME, prayerTimeFormatted)
        putExtra(EXTRA_OFFSET_MINUTES, offsetMinutesBefore)
        putExtra(EXTRA_REMINDER_TYPE, reminderType.name)
        putExtra(EXTRA_LOCATION_LABEL, locationLabel)
    }

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        const val EXTRA_ALARM_ID = "com.example.extra.ALARM_ID"
        const val EXTRA_PRAYER_NAME = "com.example.extra.PRAYER_NAME"
        const val EXTRA_PRAYER_TIME = "com.example.extra.PRAYER_TIME"
        const val EXTRA_OFFSET_MINUTES = "com.example.extra.OFFSET_MINUTES"
        const val EXTRA_REMINDER_TYPE = "com.example.extra.REMINDER_TYPE"
        const val EXTRA_LOCATION_LABEL = "com.example.extra.LOCATION_LABEL"

        fun fromScheduledAlarm(alarm: ScheduledPrayerAlarm): AlarmTriggerPayload =
            AlarmTriggerPayload(
                alarmId = alarm.alarmId,
                prayerName = alarm.prayerName,
                prayerTimeFormatted = alarm.prayerTime.format(TIME_FORMATTER),
                offsetMinutesBefore = alarm.offsetMinutesBefore,
                reminderType = alarm.reminderType,
                locationLabel = alarm.locationLabel,
            )

        fun fromIntent(intent: Intent?): AlarmTriggerPayload? {
            if (intent == null) return null
            val prayerName = PrayerName.fromNameOrNull(intent.getStringExtra(EXTRA_PRAYER_NAME))
                ?: return null
            val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, prayerName.alarmId)
            val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
            val offsetMinutes = intent.getIntExtra(EXTRA_OFFSET_MINUTES, 0)
            val reminderType = ReminderType.fromNameOrDefault(
                intent.getStringExtra(EXTRA_REMINDER_TYPE),
            )
            val locationLabel = intent.getStringExtra(EXTRA_LOCATION_LABEL).orEmpty()

            return AlarmTriggerPayload(
                alarmId = alarmId,
                prayerName = prayerName,
                prayerTimeFormatted = prayerTime,
                offsetMinutesBefore = offsetMinutes,
                reminderType = reminderType,
                locationLabel = locationLabel,
            )
        }
    }
}
