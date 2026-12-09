package com.lamz.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lamz.R
import com.lamz.domain.model.AlarmRingtonePreference
import com.lamz.domain.model.fold
import com.lamz.domain.repository.AlarmSoundRepository
import com.lamz.domain.repository.LocationRepository
import com.lamz.domain.repository.PermissionStatusRepository
import com.lamz.domain.repository.ScheduleSyncScheduler
import com.lamz.domain.usecase.RescheduleAllUpcomingAlarmsUseCase
import com.lamz.domain.usecase.SyncUpcomingSchedulesUseCase
import com.lamz.presentation.common.UiText
import com.lamz.presentation.common.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val alarmSoundRepository: AlarmSoundRepository,
    private val syncUpcomingSchedulesUseCase: SyncUpcomingSchedulesUseCase,
    private val rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase,
    private val scheduleSyncScheduler: ScheduleSyncScheduler,
    private val permissionStatusRepository: PermissionStatusRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsUiState(
            permissionSnapshot = permissionStatusRepository.getPermissionSnapshot(),
        ),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _effect = Channel<SettingsEffect>(Channel.BUFFERED)
    val effect: Flow<SettingsEffect> = _effect.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                locationRepository.observeSavedLocation(),
                locationRepository.observeLastSyncEpochMillis(),
                alarmSoundRepository.observeRingtonePreference(),
            ) { location, lastSyncMillis, ringtonePreference ->
                Triple(location, lastSyncMillis, ringtonePreference)
            }.collect { (location, lastSyncMillis, ringtonePreference) ->
                _state.update { current ->
                    current.copy(
                        location = location,
                        lastSyncFormatted = lastSyncMillis?.let(::formatTimestamp),
                        ringtonePreference = ringtonePreference,
                    )
                }
            }
        }
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.RefreshPermissions -> refreshPermissions()
            SettingsIntent.OpenChangeLocation -> emitEffect(SettingsEffect.NavigateToLocationPicker)
            SettingsIntent.OpenRingtonePicker -> emitEffect(
                SettingsEffect.LaunchRingtonePicker(_state.value.ringtonePreference.uri),
            )
            is SettingsIntent.RingtoneSelected -> saveSelectedRingtone(intent.uri, intent.title)
            SettingsIntent.SyncNow -> syncNow()
            SettingsIntent.RescheduleAlarmsNow -> rescheduleAlarmsNow()
            SettingsIntent.HandleNotificationPermissionClick -> handleNotificationPermissionClick()
            is SettingsIntent.NotificationPermissionResult -> handleNotificationPermissionResult(intent.granted)
            SettingsIntent.OpenExactAlarmSettings -> emitEffect(SettingsEffect.OpenExactAlarmSettings)
            SettingsIntent.OpenFullScreenIntentSettings -> emitEffect(SettingsEffect.OpenFullScreenIntentSettings)
            SettingsIntent.OpenBatteryOptimizationSettings -> emitEffect(SettingsEffect.OpenBatteryOptimizationSettings)
            SettingsIntent.NavigateBack -> emitEffect(SettingsEffect.NavigateBack)
        }
    }

    private fun saveSelectedRingtone(uri: String?, title: String?) {
        viewModelScope.launch {
            val cleanUri = uri?.trim()?.takeIf { it.isNotBlank() }
            val cleanTitle = title?.trim()?.takeIf { it.isNotBlank() }
            alarmSoundRepository.saveRingtonePreference(
                AlarmRingtonePreference(uri = cleanUri, title = cleanTitle),
            )
            val message = if (cleanUri != null && cleanTitle != null) {
                UiText.StringResource(
                    R.string.settings_ringtone_updated_snackbar,
                    listOf(cleanTitle),
                )
            } else {
                UiText.StringResource(R.string.settings_ringtone_default_snackbar)
            }
            _effect.send(SettingsEffect.ShowSnackbar(message))
        }
    }

    private fun refreshPermissions() {
        _state.update {
            it.copy(permissionSnapshot = permissionStatusRepository.getPermissionSnapshot())
        }
    }

    private fun handleNotificationPermissionClick() {
        val granted = permissionStatusRepository.hasNotificationPermission()
        if (!granted) {
            emitEffect(SettingsEffect.RequestPostNotificationsPermission)
        } else {
            emitEffect(SettingsEffect.OpenAppNotificationSettings)
        }
    }

    private fun handleNotificationPermissionResult(granted: Boolean) {
        refreshPermissions()
        val message = if (granted) {
            UiText.StringResource(R.string.settings_notif_perm_granted_snackbar)
        } else {
            UiText.StringResource(R.string.settings_notif_perm_denied_snackbar)
        }
        emitEffect(SettingsEffect.ShowSnackbar(message))
    }

    private fun syncNow() {
        if (_state.value.isSyncing) return
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            syncUpcomingSchedulesUseCase().fold(
                onSuccess = { result ->
                    scheduleSyncScheduler.scheduleDailyNightSync()
                    _state.update {
                        it.copy(
                            isSyncing = false,
                            permissionSnapshot = permissionStatusRepository.getPermissionSnapshot(),
                        )
                    }
                    _effect.send(
                        SettingsEffect.ShowSnackbar(
                            UiText.StringResource(
                                R.string.settings_sync_success_snackbar,
                                listOf(result.scheduledAlarms.size),
                            ),
                        ),
                    )
                },
                onFailure = { error ->
                    _state.update { it.copy(isSyncing = false) }
                    _effect.send(SettingsEffect.ShowSnackbar(error.toUiText()))
                },
            )
        }
    }

    private fun rescheduleAlarmsNow() {
        if (_state.value.isRescheduling) return
        viewModelScope.launch {
            _state.update { it.copy(isRescheduling = true) }
            val result = rescheduleAllUpcomingAlarmsUseCase()
            scheduleSyncScheduler.scheduleDailyNightSync()
            _state.update {
                it.copy(
                    isRescheduling = false,
                    permissionSnapshot = permissionStatusRepository.getPermissionSnapshot(),
                )
            }
            val message = if (result.exactAlarmPermissionGranted) {
                UiText.StringResource(
                    R.string.settings_reschedule_success_snackbar,
                    listOf(result.scheduledAlarms.size),
                )
            } else {
                UiText.StringResource(R.string.settings_reschedule_perm_missing_snackbar)
            }
            _effect.send(SettingsEffect.ShowSnackbar(message))
        }
    }

    private fun emitEffect(effect: SettingsEffect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun formatTimestamp(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(TIMESTAMP_FORMATTER)

    companion object {
        private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
        private val TIMESTAMP_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", INDONESIAN_LOCALE)
    }
}
