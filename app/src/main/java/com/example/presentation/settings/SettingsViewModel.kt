package com.example.presentation.settings

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.datastore.LocationPreferencesDataStore
import com.example.data.system.SystemPermissionHelper
import com.example.domain.repository.LocationRepository
import com.example.domain.repository.ScheduleSyncScheduler
import com.example.domain.usecase.RescheduleAllUpcomingAlarmsUseCase
import com.example.domain.usecase.SyncUpcomingSchedulesUseCase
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
    private val preferencesDataStore: LocationPreferencesDataStore,
    private val syncUpcomingSchedulesUseCase: SyncUpcomingSchedulesUseCase,
    private val rescheduleAllUpcomingAlarmsUseCase: RescheduleAllUpcomingAlarmsUseCase,
    private val scheduleSyncScheduler: ScheduleSyncScheduler,
    private val permissionHelper: SystemPermissionHelper,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsUiState(
            permissionSnapshot = permissionHelper.getPermissionSnapshot(),
        ),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _effect = Channel<SettingsEffect>(Channel.BUFFERED)
    val effect: Flow<SettingsEffect> = _effect.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                locationRepository.observeSavedLocation(),
                preferencesDataStore.observeLastSyncEpochMillis(),
            ) { location, lastSyncMillis ->
                location to lastSyncMillis
            }.collect { (location, lastSyncMillis) ->
                _state.update { current ->
                    current.copy(
                        location = location,
                        lastSyncFormatted = lastSyncMillis?.let(::formatTimestamp),
                    )
                }
            }
        }
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.RefreshPermissions -> refreshPermissions()
            SettingsIntent.OpenChangeLocation -> emitEffect(SettingsEffect.NavigateToLocationPicker)
            SettingsIntent.SyncNow -> syncNow()
            SettingsIntent.RescheduleAlarmsNow -> rescheduleAlarmsNow()
            SettingsIntent.HandleNotificationPermissionClick -> handleNotificationPermissionClick()
            is SettingsIntent.NotificationPermissionResult -> handleNotificationPermissionResult(intent.granted)
            SettingsIntent.OpenExactAlarmSettings -> emitEffect(
                SettingsEffect.LaunchSettingsIntent(
                    primaryIntent = permissionHelper.createExactAlarmSettingsIntent(),
                ),
            )
            SettingsIntent.OpenFullScreenIntentSettings -> emitEffect(
                SettingsEffect.LaunchSettingsIntent(
                    primaryIntent = permissionHelper.createFullScreenIntentSettingsIntent(),
                    fallbackIntent = permissionHelper.createAppNotificationSettingsIntent(),
                ),
            )
            SettingsIntent.OpenBatteryOptimizationSettings -> emitEffect(
                SettingsEffect.LaunchSettingsIntent(
                    primaryIntent = permissionHelper.createIgnoreBatteryOptimizationIntent(),
                    fallbackIntent = permissionHelper.createBatteryOptimizationListIntent(),
                ),
            )
            SettingsIntent.NavigateBack -> emitEffect(SettingsEffect.NavigateBack)
        }
    }

    private fun refreshPermissions() {
        _state.update {
            it.copy(permissionSnapshot = permissionHelper.getPermissionSnapshot())
        }
    }

    private fun handleNotificationPermissionClick() {
        val granted = permissionHelper.hasNotificationPermission()
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            emitEffect(SettingsEffect.RequestPostNotificationsPermission)
        } else {
            emitEffect(
                SettingsEffect.LaunchSettingsIntent(
                    primaryIntent = permissionHelper.createAppNotificationSettingsIntent(),
                ),
            )
        }
    }

    private fun handleNotificationPermissionResult(granted: Boolean) {
        refreshPermissions()
        val message = if (granted) {
            "Izin notifikasi berhasil diaktifkan."
        } else {
            "Izin notifikasi belum diberikan. Anda dapat mengaktifkannya melalui Pengaturan Sistem."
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
                            permissionSnapshot = permissionHelper.getPermissionSnapshot(),
                        )
                    }
                    _effect.send(
                        SettingsEffect.ShowSnackbar(
                            "Sinkronisasi berhasil. ${result.scheduledAlarms.size} alarm terjadwal.",
                        ),
                    )
                },
                onFailure = { error ->
                    _state.update { it.copy(isSyncing = false) }
                    _effect.send(
                        SettingsEffect.ShowSnackbar(
                            error.localizedMessage ?: "Gagal menyinkronkan jadwal dari server.",
                        ),
                    )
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
                    permissionSnapshot = permissionHelper.getPermissionSnapshot(),
                )
            }
            val message = if (result.exactAlarmPermissionGranted) {
                "${result.scheduledAlarms.size} alarm sholat berhasil dijadwalkan ulang."
            } else {
                "Izin Alarm Presisi belum aktif. Aktifkan izin di atas lalu coba lagi."
            }
            _effect.send(SettingsEffect.ShowSnackbar(message))
        }
    }

    private fun emitEffect(effect: SettingsEffect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun formatTimestamp(epochMillis: Long): String {
        val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", INDONESIAN_LOCALE)
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }

    companion object {
        private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    }
}
