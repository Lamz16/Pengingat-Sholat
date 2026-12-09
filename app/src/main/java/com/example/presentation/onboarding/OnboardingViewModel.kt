package com.example.presentation.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.domain.model.City
import com.example.domain.model.Province
import com.example.domain.usecase.GetCitiesUseCase
import com.example.domain.usecase.GetProvincesUseCase
import com.example.domain.usecase.SaveLocationAndSyncUseCase
import com.example.presentation.navigation.OnboardingRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProvincesUseCase: GetProvincesUseCase,
    private val getCitiesUseCase: GetCitiesUseCase,
    private val saveLocationAndSyncUseCase: SaveLocationAndSyncUseCase,
) : ViewModel() {

    private val route: OnboardingRoute = savedStateHandle.toRoute()

    private val _state = MutableStateFlow(
        OnboardingUiState(isEditingLocation = route.isEditingLocation),
    )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private val _effect = Channel<OnboardingEffect>(Channel.BUFFERED)
    val effect: Flow<OnboardingEffect> = _effect.receiveAsFlow()

    init {
        onIntent(OnboardingIntent.LoadProvinces)
    }

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            OnboardingIntent.LoadProvinces -> loadProvinces()
            is OnboardingIntent.SearchQueryChanged -> handleSearchQueryChanged(intent.query)
            is OnboardingIntent.SelectProvince -> selectProvince(intent.province)
            is OnboardingIntent.SelectCity -> selectCity(intent.city)
            OnboardingIntent.BackToProvinceStep -> backToProvinceStep()
            OnboardingIntent.RetryCurrentStep -> retryCurrentStep()
            OnboardingIntent.ConfirmAndSaveLocation -> confirmAndSaveLocation()
            OnboardingIntent.NavigateBack -> handleNavigateBack()
        }
    }

    private fun loadProvinces() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingProvinces = true,
                    errorMessage = null,
                )
            }

            getProvincesUseCase().fold(
                onSuccess = { provinces ->
                    _state.update { current ->
                        current.copy(
                            provinces = provinces,
                            filteredProvinces = filterProvinces(provinces, current.searchQuery),
                            isLoadingProvinces = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isLoadingProvinces = false,
                            errorMessage = error.localizedMessage
                                ?: "Gagal memuat daftar provinsi. Periksa koneksi internet Anda.",
                        )
                    }
                },
            )
        }
    }

    private fun handleSearchQueryChanged(query: String) {
        _state.update { current ->
            when (current.step) {
                OnboardingStep.SELECT_PROVINCE -> current.copy(
                    searchQuery = query,
                    filteredProvinces = filterProvinces(current.provinces, query),
                )

                OnboardingStep.SELECT_CITY -> current.copy(
                    searchQuery = query,
                    filteredCities = filterCities(current.cities, query),
                )
            }
        }
    }

    private fun selectProvince(province: Province) {
        _state.update {
            it.copy(
                selectedProvince = province,
                selectedCity = null,
                step = OnboardingStep.SELECT_CITY,
                searchQuery = "",
                cities = emptyList(),
                filteredCities = emptyList(),
                isLoadingCities = true,
                errorMessage = null,
            )
        }
        loadCities(province.name)
    }

    private fun loadCities(provinceName: String) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingCities = true,
                    errorMessage = null,
                )
            }

            getCitiesUseCase(provinceName = provinceName).fold(
                onSuccess = { cities ->
                    _state.update { current ->
                        current.copy(
                            cities = cities,
                            filteredCities = filterCities(cities, current.searchQuery),
                            isLoadingCities = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isLoadingCities = false,
                            errorMessage = error.localizedMessage
                                ?: "Gagal memuat kabupaten/kota untuk $provinceName.",
                        )
                    }
                },
            )
        }
    }

    private fun selectCity(city: City) {
        _state.update { it.copy(selectedCity = city, errorMessage = null) }
    }

    private fun backToProvinceStep() {
        _state.update { current ->
            current.copy(
                step = OnboardingStep.SELECT_PROVINCE,
                searchQuery = "",
                selectedCity = null,
                filteredProvinces = current.provinces,
                errorMessage = null,
            )
        }
    }

    private fun retryCurrentStep() {
        val current = _state.value
        when (current.step) {
            OnboardingStep.SELECT_PROVINCE -> loadProvinces()
            OnboardingStep.SELECT_CITY -> {
                val province = current.selectedProvince
                if (province != null) {
                    loadCities(province.name)
                } else {
                    loadProvinces()
                }
            }
        }
    }

    private fun confirmAndSaveLocation() {
        val current = _state.value
        val province = current.selectedProvince ?: return
        val city = current.selectedCity ?: return
        if (current.isSavingAndSyncing) return

        viewModelScope.launch {
            _state.update { it.copy(isSavingAndSyncing = true, errorMessage = null) }

            saveLocationAndSyncUseCase(
                province = province.name,
                city = city.name,
            ).fold(
                onSuccess = { result ->
                    _state.update { it.copy(isSavingAndSyncing = false) }
                    if (current.isEditingLocation) {
                        _effect.send(
                            OnboardingEffect.NavigateBackWithSuccess(
                                "Lokasi diperbarui ke ${city.name}. ${result.scheduledAlarms.size} alarm terjadwal.",
                            ),
                        )
                    } else {
                        _effect.send(OnboardingEffect.NavigateToHome)
                    }
                },
                onFailure = { error ->
                    val message = error.localizedMessage
                        ?: "Gagal menyinkronkan jadwal sholat. Silakan coba lagi."
                    _state.update {
                        it.copy(
                            isSavingAndSyncing = false,
                            errorMessage = message,
                        )
                    }
                    _effect.send(OnboardingEffect.ShowSnackbar(message))
                },
            )
        }
    }

    private fun handleNavigateBack() {
        val current = _state.value
        if (current.step == OnboardingStep.SELECT_CITY) {
            backToProvinceStep()
        } else if (current.isEditingLocation) {
            viewModelScope.launch {
                _effect.send(OnboardingEffect.NavigateBackCancelled)
            }
        }
    }

    private fun filterProvinces(provinces: List<Province>, query: String): List<Province> {
        val clean = query.trim()
        return if (clean.isBlank()) {
            provinces
        } else {
            provinces.filter { it.name.contains(clean, ignoreCase = true) }
        }
    }

    private fun filterCities(cities: List<City>, query: String): List<City> {
        val clean = query.trim()
        return if (clean.isBlank()) {
            cities
        } else {
            cities.filter { it.name.contains(clean, ignoreCase = true) }
        }
    }
}
