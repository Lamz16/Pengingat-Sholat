package com.lamz.presentation.home

import com.lamz.data.system.SystemPermissionSnapshot
import com.lamz.domain.model.DailyPrayerSchedule
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerScheduleItem
import com.lamz.domain.model.ReminderType
import com.lamz.domain.model.UserLocation
import java.time.LocalTime

data class HomeUiState(
    val dateLabel: String = "",
    val location: UserLocation? = null,
    val schedule: DailyPrayerSchedule? = null,
    val prayerItems: List<PrayerScheduleItem> = emptyList(),
    val nextPrayer: PrayerScheduleItem? = null,
    val countdownText: String = "",
    val isSyncing: Boolean = false,
    val permissionSnapshot: SystemPermissionSnapshot = SystemPermissionSnapshot(
        notificationsGranted = true,
        exactAlarmGranted = true,
        fullScreenIntentGranted = true,
        batteryOptimizationIgnored = true,
    ),
    val editingConfig: PrayerAlarmConfig? = null,
    val editingPrayerTime: LocalTime? = null,
    val customOffsetInput: String = "",
    val customOffsetError: String? = null,
    val isSavingConfig: Boolean = false,
)

sealed interface HomeIntent {
    data object RefreshSchedule : HomeIntent
    data object RefreshPermissions : HomeIntent
    data class TogglePrayerAlarm(
        val config: PrayerAlarmConfig,
        val enabled: Boolean,
    ) : HomeIntent
    data class OpenAlarmConfigSheet(val item: PrayerScheduleItem) : HomeIntent
    data object DismissAlarmConfigSheet : HomeIntent
    data class UpdateSheetEnabled(val enabled: Boolean) : HomeIntent
    data class SelectOffsetPreset(val minutes: Int) : HomeIntent
    data class UpdateCustomOffsetInput(val rawInput: String) : HomeIntent
    data class SelectReminderType(val reminderType: ReminderType) : HomeIntent
    data object SaveAlarmConfig : HomeIntent
    data object OpenSettings : HomeIntent
    data object OpenLocationPicker : HomeIntent
}

sealed interface HomeEffect {
    data object NavigateToSettings : HomeEffect
    data object NavigateToLocationPicker : HomeEffect
    data class ShowSnackbar(val message: String) : HomeEffect
}
