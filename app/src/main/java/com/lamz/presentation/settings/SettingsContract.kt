package com.lamz.presentation.settings

import androidx.compose.runtime.Immutable
import com.lamz.domain.model.AlarmRingtonePreference
import com.lamz.domain.model.PermissionSnapshot
import com.lamz.domain.model.UserLocation
import com.lamz.presentation.common.UiText

@Immutable
data class SettingsUiState(
    val location: UserLocation? = null,
    val lastSyncFormatted: String? = null,
    val ringtonePreference: AlarmRingtonePreference = AlarmRingtonePreference(),
    val permissionSnapshot: PermissionSnapshot = PermissionSnapshot(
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
    data object OpenRingtonePicker : SettingsIntent
    data class RingtoneSelected(
        val uri: String?,
        val title: String?,
    ) : SettingsIntent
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
    data class LaunchRingtonePicker(val currentUri: String?) : SettingsEffect
    data object RequestPostNotificationsPermission : SettingsEffect
    data object OpenAppNotificationSettings : SettingsEffect
    data object OpenExactAlarmSettings : SettingsEffect
    data object OpenFullScreenIntentSettings : SettingsEffect
    data object OpenBatteryOptimizationSettings : SettingsEffect
    data class ShowSnackbar(val message: UiText) : SettingsEffect
}
