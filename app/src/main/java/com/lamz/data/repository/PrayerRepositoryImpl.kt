package com.lamz.data.repository

import com.lamz.data.local.dao.PrayerAlarmConfigDao
import com.lamz.data.local.dao.PrayerScheduleDao
import com.lamz.data.local.datastore.LocationPreferencesDataStore
import com.lamz.data.local.entity.PrayerAlarmConfigEntity
import com.lamz.data.local.mapper.LocalPrayerMapper
import com.lamz.data.local.mapper.LocalPrayerMapper.toDomain
import com.lamz.data.local.mapper.LocalPrayerMapper.toDomainOrNull
import com.lamz.data.local.mapper.LocalPrayerMapper.toEntity
import com.lamz.data.remote.EquranApi
import com.lamz.data.remote.mapper.RemotePrayerMapper
import com.lamz.data.remote.safeApiCall
import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import com.lamz.domain.model.DailyPrayerSchedule
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerName
import com.lamz.domain.repository.PrayerRepository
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
    ): AppResult<List<DailyPrayerSchedule>, AppError> {
        val apiResult = safeApiCall {
            equranApi.getMonthlySchedule(
                province = province.trim(),
                city = city.trim(),
                month = month,
                year = year,
            )
        }

        return when (apiResult) {
            is AppResult.Error -> apiResult
            is AppResult.Success -> {
                val response = apiResult.data
                val data = response.data
                if (response.code != 200 || data == null || data.jadwal.isEmpty()) {
                    return AppResult.Error(AppError.Network.EmptyResponse)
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

                AppResult.Success(domainSchedules)
            }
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
        entities: List<PrayerAlarmConfigEntity>,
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
