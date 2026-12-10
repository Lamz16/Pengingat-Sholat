package com.lamz

import com.lamz.data.local.mapper.LocalPrayerMapper.toDomainOrNull
import com.lamz.data.local.mapper.LocalPrayerMapper.toEntity
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerName
import com.lamz.domain.model.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerAlarmConfigRingtoneTest {

    @Test
    fun `normalized clears blank ringtone uri and title`() {
        val config = PrayerAlarmConfig(
            prayerName = PrayerName.SUBUH,
            isEnabled = true,
            offsetMinutesBefore = 10,
            reminderType = ReminderType.RING,
            ringtoneUri = "   ",
            ringtoneTitle = "",
        ).normalized()

        assertNull(config.ringtoneUri)
        assertNull(config.ringtoneTitle)
    }

    @Test
    fun `entity mapping preserves per-prayer ringtone uri and title`() {
        val original = PrayerAlarmConfig(
            prayerName = PrayerName.MAGHRIB,
            isEnabled = true,
            offsetMinutesBefore = 5,
            reminderType = ReminderType.RING,
            ringtoneUri = "content://media/internal/audio/media/42",
            ringtoneTitle = "Adzan Maghrib",
        )

        val mappedBack = original.toEntity().toDomainOrNull()

        assertEquals(original, mappedBack)
    }
}
