package com.lamz.presentation.home

import androidx.compose.runtime.Immutable
import com.lamz.domain.model.DailyPrayerSchedule
import com.lamz.domain.model.PermissionSnapshot
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerScheduleItem
import com.lamz.domain.model.ReminderType
import com.lamz.domain.model.UserLocation
import com.lamz.presentation.common.UiText
import java.time.LocalTime

@Immutable
data class HomeUiState(
    val dateLabel: String = "",
    val location: UserLocation? = null,
    val schedule: DailyPrayerSchedule? = null,
    val prayerItems: List<PrayerScheduleItem> = emptyList(),
    val nextPrayer: PrayerScheduleItem? = null,
    val isSyncing: Boolean = false,
    val permissionSnapshot: PermissionSnapshot = PermissionSnapshot(
        notificationsGranted = true,
        exactAlarmGranted = true,
        fullScreenIntentGranted = true,
        batteryOptimizationIgnored = true,
    ),
    val editingConfig: PrayerAlarmConfig? = null,
    val editingPrayerTime: LocalTime? = null,
    val customOffsetInput: String = "",
    val customOffsetError: UiText? = null,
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
    data object PickPrayerRingtone : HomeIntent
    data class PrayerRingtoneSelected(
        val uri: String?,
        val title: String?,
    ) : HomeIntent
    data object ResetPrayerRingtone : HomeIntent
    data object SaveAlarmConfig : HomeIntent
    data object OpenSettings : HomeIntent
    data object OpenLocationPicker : HomeIntent
}

sealed interface HomeEffect {
    data object NavigateToSettings : HomeEffect
    data object NavigateToLocationPicker : HomeEffect
    data class LaunchRingtonePicker(
        val prayerDisplayName: String,
        val currentUri: String?,
    ) : HomeEffect
    data class ShowSnackbar(val message: UiText) : HomeEffect
}
