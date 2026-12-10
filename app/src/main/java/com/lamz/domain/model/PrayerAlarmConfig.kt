package com.lamz.domain.model

data class PrayerAlarmConfig(
    val prayerName: PrayerName,
    val isEnabled: Boolean = true,
    val offsetMinutesBefore: Int = 0,
    val reminderType: ReminderType = ReminderType.RING,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null,
) {
    fun normalized(): PrayerAlarmConfig = copy(
        offsetMinutesBefore = offsetMinutesBefore.coerceIn(MIN_OFFSET_MINUTES, MAX_OFFSET_MINUTES),
        ringtoneUri = ringtoneUri?.takeIf { it.isNotBlank() },
        ringtoneTitle = ringtoneTitle?.takeIf { it.isNotBlank() },
    )

    companion object {
        const val MIN_OFFSET_MINUTES = 0
        const val MAX_OFFSET_MINUTES = 120
        val PRESET_OFFSETS: List<Int> = listOf(0, 5, 10, 15, 30)

        fun defaultFor(prayerName: PrayerName): PrayerAlarmConfig = PrayerAlarmConfig(
            prayerName = prayerName,
            isEnabled = true,
            offsetMinutesBefore = 0,
            reminderType = ReminderType.RING,
        )

        fun defaultAll(): List<PrayerAlarmConfig> = PrayerName.entries.map(::defaultFor)
    }
}
