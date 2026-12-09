package com.example.domain.model

import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class PrayerTime(
    val prayerName: PrayerName,
    val time: LocalTime,
) {
    val formattedTime: String
        get() = time.format(TIME_FORMATTER)

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
