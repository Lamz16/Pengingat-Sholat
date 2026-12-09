package com.example.domain.usecase

import com.example.domain.model.City
import com.example.domain.repository.LocationRepository
import javax.inject.Inject

class GetCitiesUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    suspend operator fun invoke(
        provinceName: String,
        query: String = "",
    ): Result<List<City>> {
        val cleanProvince = provinceName.trim()
        if (cleanProvince.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama provinsi tidak boleh kosong."))
        }
        val normalizedQuery = query.trim()
        return locationRepository.getCities(cleanProvince).map { cities ->
            if (normalizedQuery.isBlank()) {
                cities
            } else {
                cities.filter { city ->
                    city.name.contains(normalizedQuery, ignoreCase = true)
                }
            }
        }
    }
}
