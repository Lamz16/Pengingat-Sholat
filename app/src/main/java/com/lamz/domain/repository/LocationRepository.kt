package com.lamz.domain.repository

import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import com.lamz.domain.model.City
import com.lamz.domain.model.Province
import com.lamz.domain.model.UserLocation
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    suspend fun getProvinces(): AppResult<List<Province>, AppError>

    suspend fun getCities(provinceName: String): AppResult<List<City>, AppError>

    fun observeSavedLocation(): Flow<UserLocation?>

    suspend fun getSavedLocation(): UserLocation?

    fun observeOnboardingCompleted(): Flow<Boolean>

    fun observeLastSyncEpochMillis(): Flow<Long?>

    suspend fun saveLocation(location: UserLocation)
}
