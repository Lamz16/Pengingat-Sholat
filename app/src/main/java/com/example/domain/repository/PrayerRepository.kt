package com.example.domain.repository

import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerAlarmConfig
import com.example.domain.model.PrayerName
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PrayerRepository {
    fun observeScheduleByDate(date: LocalDate): Flow<DailyPrayerSchedule?>

    suspend fun getScheduleByDate(date: LocalDate): DailyPrayerSchedule?

    suspend fun getSchedulesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<DailyPrayerSchedule>

    suspend fun syncMonthlySchedule(
        province: String,
        city: String,
        month: Int,
        year: Int,
    ): Result<List<DailyPrayerSchedule>>

    suspend fun deleteSchedulesOutsideLocation(
        province: String,
        city: String,
    )

    fun observeAllAlarmConfigs(): Flow<List<PrayerAlarmConfig>>

    suspend fun getAllAlarmConfigs(): List<PrayerAlarmConfig>

    suspend fun getAlarmConfig(prayerName: PrayerName): PrayerAlarmConfig

    suspend fun ensureDefaultAlarmConfigs()

    suspend fun upsertAlarmConfig(config: PrayerAlarmConfig)
}
