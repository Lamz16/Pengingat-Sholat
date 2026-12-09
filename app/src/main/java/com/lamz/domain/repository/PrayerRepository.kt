package com.lamz.domain.repository

import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import com.lamz.domain.model.DailyPrayerSchedule
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerName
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
    ): AppResult<List<DailyPrayerSchedule>, AppError>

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
