package com.example.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
data class OnboardingRoute(
    val isEditingLocation: Boolean = false,
)

@Serializable
data object HomeRoute

@Serializable
data object SettingsRoute
