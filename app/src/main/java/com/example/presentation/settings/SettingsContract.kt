package com.example.presentation.settings

import android.content.Intent
import com.example.data.system.SystemPermissionSnapshot
import com.example.domain.model.UserLocation

data class SettingsUiState(
    val location: UserLocation? = null,
    val lastSyncFormatted: String? = null,
    val permissionSnapshot: SystemPermissionSnapshot = SystemPermissionSnapshot(
        notificationsGranted = true,
        exactAlarmGranted = true,
        fullScreenIntentGranted = true,
        batteryOptimizationIgnored = true,
    ),
    val isSyncing: Boolean = false,
    val isRescheduling: Boolean = false,
)

sealed interface SettingsIntent {
    data object RefreshPermissions : SettingsIntent
    data object OpenChangeLocation : SettingsIntent
    data object SyncNow : SettingsIntent
    data object RescheduleAlarmsNow : SettingsIntent
    data object HandleNotificationPermissionClick : SettingsIntent
    data class NotificationPermissionResult(val granted: Boolean) : SettingsIntent
    data object OpenExactAlarmSettings : SettingsIntent
    data object OpenFullScreenIntentSettings : SettingsIntent
    data object OpenBatteryOptimizationSettings : SettingsIntent
    data object NavigateBack : SettingsIntent
}

sealed interface SettingsEffect {
    data object NavigateBack : SettingsEffect
    data object NavigateToLocationPicker : SettingsEffect
    data object RequestPostNotificationsPermission : SettingsEffect
    data class LaunchSettingsIntent(
        val primaryIntent: Intent,
        val fallbackIntent: Intent? = null,
    ) : SettingsEffect
    data class ShowSnackbar(val message: String) : SettingsEffect
}
