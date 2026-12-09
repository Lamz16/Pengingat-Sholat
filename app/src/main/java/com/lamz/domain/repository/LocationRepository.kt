package com.lamz.domain.repository

import com.lamz.domain.model.City
import com.lamz.domain.model.Province
import com.lamz.domain.model.UserLocation
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    suspend fun getProvinces(): Result<List<Province>>

    suspend fun getCities(provinceName: String): Result<List<City>>

    fun observeSavedLocation(): Flow<UserLocation?>

    suspend fun getSavedLocation(): UserLocation?

    fun observeOnboardingCompleted(): Flow<Boolean>

    suspend fun saveLocation(location: UserLocation)
}
