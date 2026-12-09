package com.lamz.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "prayer_schedules",
    indices = [
        Index(value = ["province", "city"]),
    ],
)
data class PrayerScheduleEntity(
    @PrimaryKey
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "day_name")
    val dayName: String,
    @ColumnInfo(name = "province")
    val province: String,
    @ColumnInfo(name = "city")
    val city: String,
    @ColumnInfo(name = "imsak")
    val imsak: String,
    @ColumnInfo(name = "subuh")
    val subuh: String,
    @ColumnInfo(name = "terbit")
    val terbit: String,
    @ColumnInfo(name = "dhuha")
    val dhuha: String,
    @ColumnInfo(name = "dzuhur")
    val dzuhur: String,
    @ColumnInfo(name = "ashar")
    val ashar: String,
    @ColumnInfo(name = "maghrib")
    val maghrib: String,
    @ColumnInfo(name = "isya")
    val isya: String,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long,
)
