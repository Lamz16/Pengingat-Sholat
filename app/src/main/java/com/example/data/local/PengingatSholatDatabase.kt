package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.data.local.dao.PrayerAlarmConfigDao
import com.example.data.local.dao.PrayerScheduleDao
import com.example.data.local.entity.PrayerAlarmConfigEntity
import com.example.data.local.entity.PrayerScheduleEntity

@Database(
    entities = [
        PrayerScheduleEntity::class,
        PrayerAlarmConfigEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PengingatSholatDatabase : RoomDatabase() {
    abstract fun prayerScheduleDao(): PrayerScheduleDao
    abstract fun prayerAlarmConfigDao(): PrayerAlarmConfigDao

    companion object {
        const val DATABASE_NAME = "pengingat_sholat.db"
    }
}
