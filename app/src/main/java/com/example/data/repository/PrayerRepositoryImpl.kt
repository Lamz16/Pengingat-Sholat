package com.example.data.repository

import com.example.data.local.dao.PrayerAlarmConfigDao
import com.example.data.local.dao.PrayerScheduleDao
import com.example.data.local.datastore.LocationPreferencesDataStore
import com.example.data.local.mapper.LocalPrayerMapper
import com.example.data.local.mapper.LocalPrayerMapper.toDomain
import com.example.data.local.mapper.LocalPrayerMapper.toDomainOrNull
import com.example.data.local.mapper.LocalPrayerMapper.toEntity
import com.example.data.remote.EquranApi
import com.example.data.remote.mapper.RemotePrayerMapper
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerAlarmConfig
import com.example.domain.model.PrayerName
import com.example.domain.repository.PrayerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerRepositoryImpl @Inject constructor(
    private val equranApi: EquranApi,
    private val scheduleDao: PrayerScheduleDao,
    private val alarmConfigDao: PrayerAlarmConfigDao,
    private val preferencesDataStore: LocationPreferencesDataStore,
) : PrayerRepository {

    override fun observeScheduleByDate(date: LocalDate): Flow<DailyPrayerSchedule?> =
        scheduleDao.observeScheduleByDate(LocalPrayerMapper.formatDate(date))
            .map { entity -> entity?.toDomain() }

    override suspend fun getScheduleByDate(date: LocalDate): DailyPrayerSchedule? =
        scheduleDao.getScheduleByDate(LocalPrayerMapper.formatDate(date))?.toDomain()

    override suspend fun getSchedulesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<DailyPrayerSchedule> =
        scheduleDao.getSchedulesInRange(
            startDateIso = LocalPrayerMapper.formatDate(startDate),
            endDateIso = LocalPrayerMapper.formatDate(endDate),
        ).map { entity -> entity.toDomain() }

    override suspend fun syncMonthlySchedule(
        province: String,
        city: String,
        month: Int,
        year: Int,
    ): Result<List<DailyPrayerSchedule>> {
        return try {
            val response = equranApi.getMonthlySchedule(
                province = province.trim(),
                city = city.trim(),
                month = month,
                year = year,
            )
            val data = response.data
            if (response.code != 200 || data == null || data.jadwal.isEmpty()) {
                return Result.failure(
                    IllegalStateException(
                        response.message.ifBlank {
                            "Jadwal sholat untuk $city ($month/$year) tidak tersedia."
                        },
                    ),
                )
            }

            val domainSchedules = RemotePrayerMapper.mapMonthlySchedule(data)
            val syncedAtMillis = System.currentTimeMillis()
            val entities = domainSchedules.map { schedule ->
                schedule.toEntity(updatedAtEpochMillis = syncedAtMillis)
            }

            scheduleDao.upsertAll(entities)
            val cutoffDate = LocalDate.now().minusDays(RETENTION_PAST_DAYS)
            scheduleDao.deleteOlderThan(LocalPrayerMapper.formatDate(cutoffDate))
            preferencesDataStore.updateLastSyncEpochMillis(syncedAtMillis)

            Result.success(domainSchedules)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSchedulesOutsideLocation(
        province: String,
        city: String,
    ) {
        scheduleDao.deleteOutsideLocation(
            province = province.trim(),
            city = city.trim(),
        )
    }

    override fun observeAllAlarmConfigs(): Flow<List<PrayerAlarmConfig>> =
        alarmConfigDao.observeAll().map(::mergeWithDefaults)

    override suspend fun getAllAlarmConfigs(): List<PrayerAlarmConfig> =
        mergeWithDefaults(alarmConfigDao.getAll())

    override suspend fun getAlarmConfig(prayerName: PrayerName): PrayerAlarmConfig =
        alarmConfigDao.getByPrayerName(prayerName.name)?.toDomainOrNull()
            ?: PrayerAlarmConfig.defaultFor(prayerName)

    override suspend fun ensureDefaultAlarmConfigs() {
        val defaultEntities = PrayerAlarmConfig.defaultAll().map { it.toEntity() }
        alarmConfigDao.insertAllIgnore(defaultEntities)
    }

    override suspend fun upsertAlarmConfig(config: PrayerAlarmConfig) {
        alarmConfigDao.upsert(config.normalized().toEntity())
    }

    private fun mergeWithDefaults(
        entities: List<com.example.data.local.entity.PrayerAlarmConfigEntity>,
    ): List<PrayerAlarmConfig> {
        val persistedMap = entities
            .mapNotNull { it.toDomainOrNull() }
            .associateBy { it.prayerName }

        return PrayerName.entries
            .sortedBy { it.order }
            .map { prayerName ->
                persistedMap[prayerName] ?: PrayerAlarmConfig.defaultFor(prayerName)
            }
    }

    companion object {
        private const val RETENTION_PAST_DAYS = 30L
    }
}
