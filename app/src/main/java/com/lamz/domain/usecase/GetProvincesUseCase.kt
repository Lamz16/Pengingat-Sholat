package com.lamz.domain.usecase

import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import com.lamz.domain.model.Province
import com.lamz.domain.model.map
import com.lamz.domain.repository.LocationRepository
import javax.inject.Inject

class GetProvincesUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    suspend operator fun invoke(query: String = ""): AppResult<List<Province>, AppError> {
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
