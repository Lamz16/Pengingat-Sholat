package com.example.domain.usecase

import com.example.domain.model.Province
import com.example.domain.repository.LocationRepository
import javax.inject.Inject

class GetProvincesUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    suspend operator fun invoke(query: String = ""): Result<List<Province>> {
        val normalizedQuery = query.trim()
        return locationRepository.getProvinces().map { provinces ->
            if (normalizedQuery.isBlank()) {
                provinces
            } else {
                provinces.filter { province ->
                    province.name.contains(normalizedQuery, ignoreCase = true)
                }
            }
        }
    }
}
