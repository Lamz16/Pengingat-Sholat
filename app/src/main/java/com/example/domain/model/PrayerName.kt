package com.example.domain.model

enum class PrayerName(
    val displayName: String,
    val alarmId: Int,
    val order: Int,
) {
    SUBUH(displayName = "Subuh", alarmId = 1001, order = 0),
    DZUHUR(displayName = "Dzuhur", alarmId = 1002, order = 1),
    ASHAR(displayName = "Ashar", alarmId = 1003, order = 2),
    MAGHRIB(displayName = "Maghrib", alarmId = 1004, order = 3),
    ISYA(displayName = "Isya", alarmId = 1005, order = 4);

    companion object {
        fun fromNameOrNull(raw: String?): PrayerName? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}
