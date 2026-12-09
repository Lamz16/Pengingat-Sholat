package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.data.local.entity.PrayerScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerScheduleDao {

    @Query("SELECT * FROM prayer_schedules WHERE date_iso = :dateIso LIMIT 1")
    fun observeScheduleByDate(dateIso: String): Flow<PrayerScheduleEntity?>

    @Query("SELECT * FROM prayer_schedules WHERE date_iso = :dateIso LIMIT 1")
    suspend fun getScheduleByDate(dateIso: String): PrayerScheduleEntity?

    @Query(
        """
        SELECT * FROM prayer_schedules
        WHERE date_iso BETWEEN :startDateIso AND :endDateIso
        ORDER BY date_iso ASC
        """,
    )
    suspend fun getSchedulesInRange(
        startDateIso: String,
        endDateIso: String,
    ): List<PrayerScheduleEntity>

    @Upsert
    suspend fun upsertAll(schedules: List<PrayerScheduleEntity>)

    @Query(
        """
        DELETE FROM prayer_schedules
        WHERE province != :province OR city != :city
        """,
    )
    suspend fun deleteOutsideLocation(province: String, city: String)

    @Query("DELETE FROM prayer_schedules WHERE date_iso < :cutoffDateIso")
    suspend fun deleteOlderThan(cutoffDateIso: String)
}
