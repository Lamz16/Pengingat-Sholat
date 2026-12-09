package com.lamz.data.repository

import com.lamz.data.local.datastore.LocationPreferencesDataStore
import com.lamz.data.remote.EquranApi
import com.lamz.data.remote.mapper.RemotePrayerMapper
import com.lamz.data.remote.safeApiCall
import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import com.lamz.domain.model.City
import com.lamz.domain.model.Province
import com.lamz.domain.model.UserLocation
import com.lamz.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val equranApi: EquranApi,
    private val preferencesDataStore: LocationPreferencesDataStore,
) : LocationRepository {

    private val cacheMutex = Mutex()
    private var cachedProvinces: List<Province>? = null
    private val cachedCitiesByProvince = mutableMapOf<String, List<City>>()

    override suspend fun getProvinces(): AppResult<List<Province>, AppError> {
        cacheMutex.withLock {
            cachedProvinces?.let { return AppResult.Success(it) }
        }

        return when (val apiResult = safeApiCall { equranApi.getProvinces() }) {
            is AppResult.Error -> apiResult
            is AppResult.Success -> {
                val response = apiResult.data
                val rawData = response.data
                if (response.code != 200 || rawData.isNullOrEmpty()) {
                    return AppResult.Error(AppError.Network.EmptyResponse)
                }
                val mapped = RemotePrayerMapper.mapProvinces(rawData)
                cacheMutex.withLock { cachedProvinces = mapped }
                AppResult.Success(mapped)
            }
        }
    }

    override suspend fun getCities(provinceName: String): AppResult<List<City>, AppError> {
        val cleanProvince = provinceName.trim()
        cacheMutex.withLock {
            cachedCitiesByProvince[cleanProvince]?.let { return AppResult.Success(it) }
        }

        return when (val apiResult = safeApiCall { equranApi.getCities(province = cleanProvince) }) {
            is AppResult.Error -> apiResult
            is AppResult.Success -> {
                val response = apiResult.data
                val rawData = response.data
                if (response.code != 200 || rawData.isNullOrEmpty()) {
                    return AppResult.Error(AppError.Network.EmptyResponse)
                }
                val mapped = RemotePrayerMapper.mapCities(
                    provinceName = cleanProvince,
                    rawList = rawData,
                )
                cacheMutex.withLock { cachedCitiesByProvince[cleanProvince] = mapped }
                AppResult.Success(mapped)
            }
        }
    }

    override fun observeSavedLocation(): Flow<UserLocation?> =
        preferencesDataStore.observeSavedLocation()

    override suspend fun getSavedLocation(): UserLocation? =
        preferencesDataStore.getSavedLocation()

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        preferencesDataStore.observeOnboardingCompleted()

    override fun observeLastSyncEpochMillis(): Flow<Long?> =
        preferencesDataStore.observeLastSyncEpochMillis()

    override suspend fun saveLocation(location: UserLocation) {
        preferencesDataStore.saveLocation(location)
    }
}
