package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.example.data.local.entity.PrayerAlarmConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerAlarmConfigDao {

    @Query("SELECT * FROM prayer_alarm_configs")
    fun observeAll(): Flow<List<PrayerAlarmConfigEntity>>

    @Query("SELECT * FROM prayer_alarm_configs")
    suspend fun getAll(): List<PrayerAlarmConfigEntity>

    @Query("SELECT * FROM prayer_alarm_configs WHERE prayer_name = :prayerName LIMIT 1")
    suspend fun getByPrayerName(prayerName: String): PrayerAlarmConfigEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(configs: List<PrayerAlarmConfigEntity>)

    @Upsert
    suspend fun upsert(config: PrayerAlarmConfigEntity)
}
