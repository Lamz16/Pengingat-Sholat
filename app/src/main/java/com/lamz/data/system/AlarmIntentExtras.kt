package com.lamz.data.system

import android.content.Intent
import com.lamz.BuildConfig
import com.lamz.domain.model.PrayerName
import com.lamz.domain.model.ReminderType
import com.lamz.domain.model.ScheduledPrayerAlarm
import java.time.format.DateTimeFormatter

data class AlarmTriggerPayload(
    val alarmId: Int,
    val prayerName: PrayerName,
    val prayerTimeFormatted: String,
    val offsetMinutesBefore: Int,
    val reminderType: ReminderType,
    val locationLabel: String,
    val ringtoneUri: String? = null,
) {
    fun writeToIntent(intent: Intent): Intent = intent.apply {
        putExtra(EXTRA_ALARM_ID, alarmId)
        putExtra(EXTRA_PRAYER_NAME, prayerName.name)
        putExtra(EXTRA_PRAYER_TIME, prayerTimeFormatted)
        putExtra(EXTRA_OFFSET_MINUTES, offsetMinutesBefore)
        putExtra(EXTRA_REMINDER_TYPE, reminderType.name)
        putExtra(EXTRA_LOCATION_LABEL, locationLabel)
        if (!ringtoneUri.isNullOrBlank()) {
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
        } else {
            removeExtra(EXTRA_RINGTONE_URI)
        }
    }

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        val EXTRA_ALARM_ID = "${BuildConfig.APPLICATION_ID}.extra.ALARM_ID"
        val EXTRA_PRAYER_NAME = "${BuildConfig.APPLICATION_ID}.extra.PRAYER_NAME"
        val EXTRA_PRAYER_TIME = "${BuildConfig.APPLICATION_ID}.extra.PRAYER_TIME"
        val EXTRA_OFFSET_MINUTES = "${BuildConfig.APPLICATION_ID}.extra.OFFSET_MINUTES"
        val EXTRA_REMINDER_TYPE = "${BuildConfig.APPLICATION_ID}.extra.REMINDER_TYPE"
        val EXTRA_LOCATION_LABEL = "${BuildConfig.APPLICATION_ID}.extra.LOCATION_LABEL"
        val EXTRA_RINGTONE_URI = "${BuildConfig.APPLICATION_ID}.extra.RINGTONE_URI"

        fun fromScheduledAlarm(alarm: ScheduledPrayerAlarm): AlarmTriggerPayload =
            AlarmTriggerPayload(
                alarmId = alarm.alarmId,
                prayerName = alarm.prayerName,
                prayerTimeFormatted = alarm.prayerTime.format(TIME_FORMATTER),
                offsetMinutesBefore = alarm.offsetMinutesBefore,
                reminderType = alarm.reminderType,
                locationLabel = alarm.locationLabel,
                ringtoneUri = alarm.ringtoneUri,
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
            val ringtoneUri = intent.getStringExtra(EXTRA_RINGTONE_URI)?.takeIf { it.isNotBlank() }

            return AlarmTriggerPayload(
                alarmId = alarmId,
                prayerName = prayerName,
                prayerTimeFormatted = prayerTime,
                offsetMinutesBefore = offsetMinutes,
                reminderType = reminderType,
                locationLabel = locationLabel,
                ringtoneUri = ringtoneUri,
            )
        }
    }
}
