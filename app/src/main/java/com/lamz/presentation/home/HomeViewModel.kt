package com.lamz.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lamz.R
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.PrayerScheduleItem
import com.lamz.domain.model.ReminderType
import com.lamz.domain.model.TodayScheduleOverview
import com.lamz.domain.model.fold
import com.lamz.domain.repository.PermissionStatusRepository
import com.lamz.domain.usecase.ObserveTodayScheduleUseCase
import com.lamz.domain.usecase.SyncUpcomingSchedulesUseCase
import com.lamz.domain.usecase.UpdatePrayerAlarmConfigUseCase
import com.lamz.presentation.common.UiText
import com.lamz.presentation.common.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val observeTodayScheduleUseCase: ObserveTodayScheduleUseCase,
    private val updatePrayerAlarmConfigUseCase: UpdatePrayerAlarmConfigUseCase,
    private val syncUpcomingSchedulesUseCase: SyncUpcomingSchedulesUseCase,
    private val permissionStatusRepository: PermissionStatusRepository,
) : ViewModel() {

    private val currentDateFlow = MutableStateFlow(LocalDate.now())

    private val _state = MutableStateFlow(
        HomeUiState(
            dateLabel = formatIndonesianDate(LocalDate.now()),
            permissionSnapshot = permissionStatusRepository.getPermissionSnapshot(),
        ),
    )
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _countdownText = MutableStateFlow("")
    val countdownText: StateFlow<String> = _countdownText.asStateFlow()

    private val _effect = Channel<HomeEffect>(Channel.BUFFERED)
    val effect: Flow<HomeEffect> = _effect.receiveAsFlow()

    init {
        observeSchedule()
        startCountdownTicker()
    }

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.RefreshSchedule -> refreshSchedule()
            HomeIntent.RefreshPermissions -> refreshPermissions()
            is HomeIntent.TogglePrayerAlarm -> togglePrayerAlarm(intent.config, intent.enabled)
            is HomeIntent.OpenAlarmConfigSheet -> openAlarmConfigSheet(intent.item)
            HomeIntent.DismissAlarmConfigSheet -> dismissAlarmConfigSheet()
            is HomeIntent.UpdateSheetEnabled -> updateSheetEnabled(intent.enabled)
            is HomeIntent.SelectOffsetPreset -> selectOffsetPreset(intent.minutes)
            is HomeIntent.UpdateCustomOffsetInput -> updateCustomOffsetInput(intent.rawInput)
            is HomeIntent.SelectReminderType -> selectReminderType(intent.reminderType)
            HomeIntent.PickPrayerRingtone -> pickPrayerRingtone()
            is HomeIntent.PrayerRingtoneSelected -> updatePrayerRingtone(intent.uri, intent.title)
            HomeIntent.ResetPrayerRingtone -> resetPrayerRingtone()
            HomeIntent.SaveAlarmConfig -> saveAlarmConfig()
            HomeIntent.OpenSettings -> emitEffect(HomeEffect.NavigateToSettings)
            HomeIntent.OpenLocationPicker -> emitEffect(HomeEffect.NavigateToLocationPicker)
        }
    }

    private fun observeSchedule() {
        viewModelScope.launch {
            currentDateFlow
                .flatMapLatest { date -> observeTodayScheduleUseCase(date = date) }
                .collect { overview ->
                    applyOverview(overview, LocalTime.now())
                }
        }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val today = LocalDate.now()
                if (today != currentDateFlow.value) {
                    currentDateFlow.value = today
                }
                val nowTime = LocalTime.now()
                val current = _state.value
                val recalculatedItems = recalculateTimingFlags(current.prayerItems, nowTime)
                val nextPrayer = recalculatedItems.firstOrNull { it.isNext }
                val newDateLabel = formatIndonesianDate(today)

                _countdownText.value = buildCountdownText(nextPrayer, nowTime)

                if (recalculatedItems != current.prayerItems ||
                    nextPrayer != current.nextPrayer ||
                    newDateLabel != current.dateLabel
                ) {
                    _state.update { stateValue ->
                        stateValue.copy(
                            dateLabel = newDateLabel,
                            prayerItems = recalculatedItems,
                            nextPrayer = nextPrayer,
                        )
                    }
                }
            }
        }
    }

    private fun applyOverview(overview: TodayScheduleOverview, nowTime: LocalTime) {
        val items = recalculateTimingFlags(overview.items, nowTime)
        val nextPrayer = items.firstOrNull { it.isNext }
        _countdownText.value = buildCountdownText(nextPrayer, nowTime)
        _state.update { current ->
            current.copy(
                dateLabel = formatIndonesianDate(overview.date),
                location = overview.location,
                schedule = overview.schedule,
                prayerItems = items,
                nextPrayer = nextPrayer,
            )
        }
    }

    private fun recalculateTimingFlags(
        items: List<PrayerScheduleItem>,
        nowTime: LocalTime,
    ): List<PrayerScheduleItem> {
        if (items.isEmpty()) return emptyList()
        val withPassed = items.map { item ->
            item.copy(
                isPassed = item.prayerTime.time.isBefore(nowTime),
                isNext = false,
            )
        }
        val nextName = withPassed.firstOrNull { !it.isPassed }?.prayerTime?.prayerName
        return withPassed.map { item ->
            item.copy(isNext = item.prayerTime.prayerName == nextName)
        }
    }

    private fun buildCountdownText(
        nextPrayer: PrayerScheduleItem?,
        nowTime: LocalTime,
    ): String {
        if (nextPrayer == null) return ""
        val remaining = Duration.between(nowTime, nextPrayer.prayerTime.time)
        if (remaining.isNegative || remaining.isZero) return "00:00:00"
        val totalSeconds = remaining.seconds
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun refreshPermissions() {
        _state.update {
            it.copy(permissionSnapshot = permissionStatusRepository.getPermissionSnapshot())
        }
    }

    private fun refreshSchedule() {
        if (_state.value.isSyncing) return
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            syncUpcomingSchedulesUseCase().fold(
                onSuccess = { result ->
                    _state.update {
                        it.copy(
                            isSyncing = false,
                            permissionSnapshot = permissionStatusRepository.getPermissionSnapshot(),
                        )
                    }
                    _effect.send(
                        HomeEffect.ShowSnackbar(
                            UiText.StringResource(
                                R.string.home_sync_success_snackbar,
                                listOf(result.scheduledAlarms.size),
                            ),
                        ),
                    )
                },
                onFailure = { error ->
                    _state.update { it.copy(isSyncing = false) }
                    _effect.send(HomeEffect.ShowSnackbar(error.toUiText()))
                },
            )
        }
    }

    private fun togglePrayerAlarm(config: PrayerAlarmConfig, enabled: Boolean) {
        viewModelScope.launch {
            val updated = config.copy(isEnabled = enabled)
            val result = updatePrayerAlarmConfigUseCase(updated)
            val message = when {
                !enabled -> UiText.StringResource(
                    R.string.home_toggle_disabled_snackbar,
                    listOf(config.prayerName.displayName),
                )
                !result.exactAlarmPermissionGranted -> UiText.StringResource(
                    R.string.home_toggle_enabled_perm_snackbar,
                    listOf(config.prayerName.displayName),
                )
                else -> UiText.StringResource(
                    R.string.home_toggle_enabled_snackbar,
                    listOf(config.prayerName.displayName),
                )
            }
            _effect.send(HomeEffect.ShowSnackbar(message))
        }
    }

    private fun openAlarmConfigSheet(item: PrayerScheduleItem) {
        val currentConfig = item.alarmConfig
        val isCustomOffset = currentConfig.offsetMinutesBefore !in PrayerAlarmConfig.PRESET_OFFSETS
        _state.update {
            it.copy(
                editingConfig = currentConfig,
                editingPrayerTime = item.prayerTime.time,
                customOffsetInput = if (isCustomOffset) {
                    currentConfig.offsetMinutesBefore.toString()
                } else {
                    ""
                },
                customOffsetError = null,
            )
        }
    }

    private fun dismissAlarmConfigSheet() {
        _state.update {
            it.copy(
                editingConfig = null,
                editingPrayerTime = null,
                customOffsetInput = "",
                customOffsetError = null,
                isSavingConfig = false,
            )
        }
    }

    private fun updateSheetEnabled(enabled: Boolean) {
        _state.update { current ->
            val editing = current.editingConfig ?: return@update current
            current.copy(editingConfig = editing.copy(isEnabled = enabled))
        }
    }

    private fun selectOffsetPreset(minutes: Int) {
        _state.update { current ->
            val editing = current.editingConfig ?: return@update current
            current.copy(
                editingConfig = editing.copy(offsetMinutesBefore = minutes),
                customOffsetInput = "",
                customOffsetError = null,
            )
        }
    }

    private fun updateCustomOffsetInput(rawInput: String) {
        val digitsOnly = rawInput.filter(Char::isDigit).take(3)
        _state.update { current ->
            val editing = current.editingConfig ?: return@update current
            if (digitsOnly.isEmpty()) {
                return@update current.copy(
                    customOffsetInput = "",
                    customOffsetError = null,
                )
            }
            val parsed = digitsOnly.toIntOrNull()
            if (parsed == null || parsed < PrayerAlarmConfig.MIN_OFFSET_MINUTES ||
                parsed > PrayerAlarmConfig.MAX_OFFSET_MINUTES
            ) {
                current.copy(
                    customOffsetInput = digitsOnly,
                    customOffsetError = UiText.StringResource(R.string.home_custom_offset_error),
                )
            } else {
                current.copy(
                    customOffsetInput = digitsOnly,
                    customOffsetError = null,
                    editingConfig = editing.copy(offsetMinutesBefore = parsed),
                )
            }
        }
    }

    private fun selectReminderType(reminderType: ReminderType) {
        _state.update { current ->
            val editing = current.editingConfig ?: return@update current
            current.copy(editingConfig = editing.copy(reminderType = reminderType))
        }
    }

    private fun pickPrayerRingtone() {
        val editing = _state.value.editingConfig ?: return
        emitEffect(
            HomeEffect.LaunchRingtonePicker(
                prayerDisplayName = editing.prayerName.displayName,
                currentUri = editing.ringtoneUri,
            ),
        )
    }

    private fun updatePrayerRingtone(uri: String?, title: String?) {
        _state.update { current ->
            val editing = current.editingConfig ?: return@update current
            current.copy(
                editingConfig = editing.copy(
                    ringtoneUri = uri?.takeIf { it.isNotBlank() },
                    ringtoneTitle = title?.takeIf { it.isNotBlank() },
                ),
            )
        }
    }

    private fun resetPrayerRingtone() {
        _state.update { current ->
            val editing = current.editingConfig ?: return@update current
            current.copy(
                editingConfig = editing.copy(
                    ringtoneUri = null,
                    ringtoneTitle = null,
                ),
            )
        }
    }

    private fun saveAlarmConfig() {
        val current = _state.value
        val configToSave = current.editingConfig ?: return
        if (current.customOffsetError != null || current.isSavingConfig) return

        viewModelScope.launch {
            _state.update { it.copy(isSavingConfig = true) }
            val result = updatePrayerAlarmConfigUseCase(configToSave)
            _state.update {
                it.copy(
                    editingConfig = null,
                    editingPrayerTime = null,
                    customOffsetInput = "",
                    customOffsetError = null,
                    isSavingConfig = false,
                    permissionSnapshot = permissionStatusRepository.getPermissionSnapshot(),
                )
            }

            val message = if (!configToSave.isEnabled) {
                UiText.StringResource(
                    R.string.home_toggle_disabled_snackbar,
                    listOf(configToSave.prayerName.displayName),
                )
            } else {
                val modeLabel = if (configToSave.reminderType == ReminderType.RING) "Dering" else "Senyap"
                val needsPerm = !result.exactAlarmPermissionGranted
                when {
                    configToSave.offsetMinutesBefore == 0 && needsPerm -> UiText.StringResource(
                        R.string.home_save_config_exact_perm_snackbar,
                        listOf(configToSave.prayerName.displayName, modeLabel),
                    )
                    configToSave.offsetMinutesBefore == 0 -> UiText.StringResource(
                        R.string.home_save_config_exact_snackbar,
                        listOf(configToSave.prayerName.displayName, modeLabel),
                    )
                    needsPerm -> UiText.StringResource(
                        R.string.home_save_config_before_perm_snackbar,
                        listOf(
                            configToSave.prayerName.displayName,
                            modeLabel,
                            configToSave.offsetMinutesBefore,
                        ),
                    )
                    else -> UiText.StringResource(
                        R.string.home_save_config_before_snackbar,
                        listOf(
                            configToSave.prayerName.displayName,
                            modeLabel,
                            configToSave.offsetMinutesBefore,
                        ),
                    )
                }
            }
            _effect.send(HomeEffect.ShowSnackbar(message))
        }
    }

    private fun emitEffect(effect: HomeEffect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun formatIndonesianDate(date: LocalDate): String =
        date.format(INDONESIAN_DATE_FORMATTER)

    companion object {
        private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
        private val INDONESIAN_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", INDONESIAN_LOCALE)
    }
}
