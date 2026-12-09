package com.example.domain.repository

import com.example.domain.model.City
import com.example.domain.model.Province
import com.example.domain.model.UserLocation
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    suspend fun getProvinces(): Result<List<Province>>

    suspend fun getCities(provinceName: String): Result<List<City>>

    fun observeSavedLocation(): Flow<UserLocation?>

    suspend fun getSavedLocation(): UserLocation?

    fun observeOnboardingCompleted(): Flow<Boolean>

    suspend fun saveLocation(location: UserLocation)
}
