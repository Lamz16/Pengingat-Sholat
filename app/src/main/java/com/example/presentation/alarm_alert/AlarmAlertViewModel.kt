package com.example.presentation.alarm_alert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.system.ActiveAlarmStateHolder
import com.example.data.system.AlarmTriggerPayload
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmAlertViewModel @Inject constructor(
    private val activeAlarmStateHolder: ActiveAlarmStateHolder,
) : ViewModel() {

    private val _state = MutableStateFlow(AlarmAlertUiState())
    val state: StateFlow<AlarmAlertUiState> = _state.asStateFlow()

    private val _effect = Channel<AlarmAlertEffect>(Channel.BUFFERED)
    val effect: Flow<AlarmAlertEffect> = _effect.receiveAsFlow()

    init {
        activeAlarmStateHolder.activeAlarm.value?.let { activePayload ->
            applyPayload(activePayload)
        }

        viewModelScope.launch {
            activeAlarmStateHolder.activeAlarm
                .drop(1)
                .filter { it == null }
                .collect {
                    _effect.send(AlarmAlertEffect.StopRingServiceAndFinish)
                }
        }
    }

    fun onIntent(intent: AlarmAlertIntent) {
        when (intent) {
            is AlarmAlertIntent.Initialize -> applyPayload(intent.payload)
            AlarmAlertIntent.DismissAlarm -> dismissAlarm()
        }
    }

    private fun applyPayload(payload: AlarmTriggerPayload) {
        _state.update { current ->
            current.copy(
                prayerName = payload.prayerName,
                prayerTimeFormatted = payload.prayerTimeFormatted.ifBlank { "--:--" },
                offsetMinutesBefore = payload.offsetMinutesBefore,
                locationLabel = payload.locationLabel,
                isDismissing = false,
            )
        }
    }

    private fun dismissAlarm() {
        if (_state.value.isDismissing) return
        _state.update { it.copy(isDismissing = true) }
        viewModelScope.launch {
            _effect.send(AlarmAlertEffect.StopRingServiceAndFinish)
        }
    }
}
