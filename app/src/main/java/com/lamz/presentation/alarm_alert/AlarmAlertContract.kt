package com.lamz.presentation.alarm_alert

import androidx.compose.runtime.Immutable
import com.lamz.data.system.AlarmTriggerPayload
import com.lamz.domain.model.PrayerName

@Immutable
data class AlarmAlertUiState(
    val prayerName: PrayerName = PrayerName.SUBUH,
    val prayerTimeFormatted: String = "--:--",
    val offsetMinutesBefore: Int = 0,
    val locationLabel: String = "",
    val isDismissing: Boolean = false,
)

sealed interface AlarmAlertIntent {
    data class Initialize(val payload: AlarmTriggerPayload) : AlarmAlertIntent
    data object DismissAlarm : AlarmAlertIntent
}

sealed interface AlarmAlertEffect {
    data object StopRingServiceAndFinish : AlarmAlertEffect
}
