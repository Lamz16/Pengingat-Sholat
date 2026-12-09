package com.example.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class DailyPrayerSchedule(
    val date: LocalDate,
    val dayName: String,
    val province: String,
    val city: String,
    val imsak: LocalTime,
    val subuh: LocalTime,
    val terbit: LocalTime,
    val dhuha: LocalTime,
    val dzuhur: LocalTime,
    val ashar: LocalTime,
    val maghrib: LocalTime,
    val isya: LocalTime,
) {
    fun timeFor(prayerName: PrayerName): LocalTime = when (prayerName) {
        PrayerName.SUBUH -> subuh
        PrayerName.DZUHUR -> dzuhur
        PrayerName.ASHAR -> ashar
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISYA -> isya
    }

    fun mainPrayers(): List<PrayerTime> = listOf(
        PrayerTime(PrayerName.SUBUH, subuh),
        PrayerTime(PrayerName.DZUHUR, dzuhur),
        PrayerTime(PrayerName.ASHAR, ashar),
        PrayerTime(PrayerName.MAGHRIB, maghrib),
        PrayerTime(PrayerName.ISYA, isya),
    )
}
