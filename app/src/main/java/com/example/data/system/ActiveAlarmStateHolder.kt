package com.example.data.system

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActiveAlarmStateHolder @Inject constructor() {

    private val _activeAlarm = MutableStateFlow<AlarmTriggerPayload?>(null)
    val activeAlarm: StateFlow<AlarmTriggerPayload?> = _activeAlarm.asStateFlow()

    fun setActiveAlarm(payload: AlarmTriggerPayload) {
        _activeAlarm.value = payload
    }

    fun clearActiveAlarm() {
        _activeAlarm.value = null
    }
}
