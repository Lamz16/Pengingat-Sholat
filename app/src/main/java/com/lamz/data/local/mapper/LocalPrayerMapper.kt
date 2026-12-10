package com.lamz.data.local.mapper

import com.lamz.data.local.entity.PrayerAlarmConfigEntity
import com.lamz.data.local.entity.PrayerScheduleEntity
import com.lamz.domain.model.DailyPrayerSchedule
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerName
import com.lamz.domain.model.ReminderType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

object LocalPrayerMapper {

    private val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun formatDate(date: LocalDate): String = date.format(ISO_DATE_FORMATTER)

    fun PrayerScheduleEntity.toDomain(): DailyPrayerSchedule = DailyPrayerSchedule(
        date = LocalDate.parse(dateIso, ISO_DATE_FORMATTER),
        dayName = dayName,
        province = province,
        city = city,
        imsak = LocalTime.parse(imsak, TIME_FORMATTER),
        subuh = LocalTime.parse(subuh, TIME_FORMATTER),
        terbit = LocalTime.parse(terbit, TIME_FORMATTER),
        dhuha = LocalTime.parse(dhuha, TIME_FORMATTER),
        dzuhur = LocalTime.parse(dzuhur, TIME_FORMATTER),
        ashar = LocalTime.parse(ashar, TIME_FORMATTER),
        maghrib = LocalTime.parse(maghrib, TIME_FORMATTER),
        isya = LocalTime.parse(isya, TIME_FORMATTER),
    )

    fun DailyPrayerSchedule.toEntity(
        updatedAtEpochMillis: Long = System.currentTimeMillis(),
    ): PrayerScheduleEntity = PrayerScheduleEntity(
        dateIso = formatDate(date),
        dayName = dayName,
        province = province,
        city = city,
        imsak = imsak.format(TIME_FORMATTER),
        subuh = subuh.format(TIME_FORMATTER),
        terbit = terbit.format(TIME_FORMATTER),
        dhuha = dhuha.format(TIME_FORMATTER),
        dzuhur = dzuhur.format(TIME_FORMATTER),
        ashar = ashar.format(TIME_FORMATTER),
        maghrib = maghrib.format(TIME_FORMATTER),
        isya = isya.format(TIME_FORMATTER),
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    fun PrayerAlarmConfigEntity.toDomainOrNull(): PrayerAlarmConfig? {
        val prayer = PrayerName.fromNameOrNull(prayerName) ?: return null
        return PrayerAlarmConfig(
            prayerName = prayer,
            isEnabled = isEnabled,
            offsetMinutesBefore = offsetMinutesBefore,
            reminderType = ReminderType.fromNameOrDefault(reminderType),
            ringtoneUri = ringtoneUri,
            ringtoneTitle = ringtoneTitle,
        ).normalized()
    }

    fun PrayerAlarmConfig.toEntity(): PrayerAlarmConfigEntity {
        val clean = normalized()
        return PrayerAlarmConfigEntity(
            prayerName = clean.prayerName.name,
            isEnabled = clean.isEnabled,
            offsetMinutesBefore = clean.offsetMinutesBefore,
            reminderType = clean.reminderType.name,
            ringtoneUri = clean.ringtoneUri,
            ringtoneTitle = clean.ringtoneTitle,
        )
    }
}
