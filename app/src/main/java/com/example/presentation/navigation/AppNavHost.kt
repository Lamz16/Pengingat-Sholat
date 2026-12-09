package com.example.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.presentation.home.HomeRouteScreen
import com.example.presentation.onboarding.OnboardingRouteScreen
import com.example.presentation.settings.SettingsRouteScreen

@Composable
fun PengingatSholatNavHost(
    startDestination: Any,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable<OnboardingRoute> {
            OnboardingRouteScreen(
                onNavigateToHome = {
                    navController.navigate(HomeRoute) {
                        popUpTo<OnboardingRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
            )
        }

        composable<HomeRoute> {
            HomeRouteScreen(
                onNavigateToSettings = {
                    navController.navigate(SettingsRoute) {
                        launchSingleTop = true
                    }
                },
                onNavigateToLocationPicker = {
                    navController.navigate(OnboardingRoute(isEditingLocation = true)) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<SettingsRoute> {
            SettingsRouteScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToLocationPicker = {
                    navController.navigate(OnboardingRoute(isEditingLocation = true)) {
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}
