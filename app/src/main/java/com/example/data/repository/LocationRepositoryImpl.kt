package com.example.data.repository

import com.example.data.local.datastore.LocationPreferencesDataStore
import com.example.data.remote.EquranApi
import com.example.data.remote.mapper.RemotePrayerMapper
import com.example.domain.model.City
import com.example.domain.model.Province
import com.example.domain.model.UserLocation
import com.example.domain.repository.LocationRepository
import kotlinx.coroutines.CancellationException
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

    override suspend fun getProvinces(): Result<List<Province>> {
        cacheMutex.withLock {
            cachedProvinces?.let { return Result.success(it) }
        }

        return try {
            val response = equranApi.getProvinces()
            val rawData = response.data
            if (response.code != 200 || rawData.isNullOrEmpty()) {
                return Result.failure(
                    IllegalStateException(
                        response.message.ifBlank { "Gagal memuat daftar provinsi dari server." },
                    ),
                )
            }
            val mapped = RemotePrayerMapper.mapProvinces(rawData)
            cacheMutex.withLock { cachedProvinces = mapped }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCities(provinceName: String): Result<List<City>> {
        val cleanProvince = provinceName.trim()
        cacheMutex.withLock {
            cachedCitiesByProvince[cleanProvince]?.let { return Result.success(it) }
        }

        return try {
            val response = equranApi.getCities(province = cleanProvince)
            val rawData = response.data
            if (response.code != 200 || rawData.isNullOrEmpty()) {
                return Result.failure(
                    IllegalStateException(
                        response.message.ifBlank {
                            "Gagal memuat daftar kabupaten/kota untuk $cleanProvince."
                        },
                    ),
                )
            }
            val mapped = RemotePrayerMapper.mapCities(
                provinceName = cleanProvince,
                rawList = rawData,
            )
            cacheMutex.withLock { cachedCitiesByProvince[cleanProvince] = mapped }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeSavedLocation(): Flow<UserLocation?> =
        preferencesDataStore.observeSavedLocation()

    override suspend fun getSavedLocation(): UserLocation? =
        preferencesDataStore.getSavedLocation()

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        preferencesDataStore.observeOnboardingCompleted()

    override suspend fun saveLocation(location: UserLocation) {
        preferencesDataStore.saveLocation(location)
    }
}
