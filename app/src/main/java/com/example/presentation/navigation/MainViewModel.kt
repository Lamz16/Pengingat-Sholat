package com.example.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface AppStartState {
    data object Loading : AppStartState
    data object Onboarding : AppStartState
    data object Home : AppStartState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    locationRepository: LocationRepository,
) : ViewModel() {

    val startState: StateFlow<AppStartState> = locationRepository
        .observeOnboardingCompleted()
        .map { completed ->
            if (completed) AppStartState.Home else AppStartState.Onboarding
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppStartState.Loading,
        )
}
