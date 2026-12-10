package com.lamz.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_alarm_configs")
data class PrayerAlarmConfigEntity(
    @PrimaryKey
    @ColumnInfo(name = "prayer_name")
    val prayerName: String,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean,
    @ColumnInfo(name = "offset_minutes_before")
    val offsetMinutesBefore: Int,
    @ColumnInfo(name = "reminder_type")
    val reminderType: String,
    @ColumnInfo(name = "ringtone_uri")
    val ringtoneUri: String? = null,
    @ColumnInfo(name = "ringtone_title")
    val ringtoneTitle: String? = null,
)
