package com.lamz.presentation.onboarding

import androidx.compose.runtime.Immutable
import com.lamz.domain.model.City
import com.lamz.domain.model.Province
import com.lamz.presentation.common.UiText

enum class OnboardingStep {
    SELECT_PROVINCE,
    SELECT_CITY,
}

@Immutable
data class OnboardingUiState(
    val isEditingLocation: Boolean = false,
    val step: OnboardingStep = OnboardingStep.SELECT_PROVINCE,
    val provinces: List<Province> = emptyList(),
    val filteredProvinces: List<Province> = emptyList(),
    val cities: List<City> = emptyList(),
    val filteredCities: List<City> = emptyList(),
    val searchQuery: String = "",
    val selectedProvince: Province? = null,
    val selectedCity: City? = null,
    val isLoadingProvinces: Boolean = false,
    val isLoadingCities: Boolean = false,
    val isSavingAndSyncing: Boolean = false,
    val errorMessage: UiText? = null,
) {
    val canSave: Boolean
        get() = selectedProvince != null && selectedCity != null && !isSavingAndSyncing
}

sealed interface OnboardingIntent {
    data object LoadProvinces : OnboardingIntent
    data class SearchQueryChanged(val query: String) : OnboardingIntent
    data class SelectProvince(val province: Province) : OnboardingIntent
    data class SelectCity(val city: City) : OnboardingIntent
    data object BackToProvinceStep : OnboardingIntent
    data object RetryCurrentStep : OnboardingIntent
    data object ConfirmAndSaveLocation : OnboardingIntent
    data object NavigateBack : OnboardingIntent
}

sealed interface OnboardingEffect {
    data object NavigateToHome : OnboardingEffect
    data class NavigateBackWithSuccess(val message: UiText) : OnboardingEffect
    data object NavigateBackCancelled : OnboardingEffect
    data class ShowSnackbar(val message: UiText) : OnboardingEffect
}
