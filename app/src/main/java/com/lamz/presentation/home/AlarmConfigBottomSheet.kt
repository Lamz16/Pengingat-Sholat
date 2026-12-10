package com.lamz.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lamz.R
import com.lamz.domain.model.PrayerAlarmConfig
import com.lamz.domain.model.ReminderType
import com.lamz.presentation.common.UiText
import com.lamz.ui.theme.MonoTimeFontFamily
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val SHEET_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmConfigBottomSheet(
    config: PrayerAlarmConfig,
    prayerTime: LocalTime?,
    customOffsetInput: String,
    customOffsetError: UiText?,
    isSaving: Boolean,
    onIntent: (HomeIntent) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val triggerTime = prayerTime?.minusMinutes(config.offsetMinutesBefore.toLong())

    ModalBottomSheet(
        onDismissRequest = { onIntent(HomeIntent.DismissAlarmConfigSheet) },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sheet_config_title, config.prayerName.displayName),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (prayerTime != null && triggerTime != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (config.isEnabled) {
                                    "Adzan ${prayerTime.format(SHEET_TIME_FORMATTER)} • Alarm ${triggerTime.format(SHEET_TIME_FORMATTER)}"
                                } else {
                                    "Adzan ${prayerTime.format(SHEET_TIME_FORMATTER)} • Pengingat nonaktif"
                                },
                                fontFamily = MonoTimeFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.sheet_enable_label),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Switch(
                        checked = config.isEnabled,
                        onCheckedChange = { onIntent(HomeIntent.UpdateSheetEnabled(it)) },
                        modifier = Modifier.testTag("sheet_enable_switch"),
                    )
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.sheet_offset_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PrayerAlarmConfig.PRESET_OFFSETS.forEach { presetMinutes ->
                        val isSelected = customOffsetInput.isEmpty() &&
                            config.offsetMinutesBefore == presetMinutes
                        FilterChip(
                            selected = isSelected,
                            enabled = config.isEnabled,
                            onClick = { onIntent(HomeIntent.SelectOffsetPreset(presetMinutes)) },
                            label = {
                                Text(
                                    text = if (presetMinutes == 0) {
                                        stringResource(R.string.sheet_offset_exact)
                                    } else {
                                        stringResource(R.string.sheet_offset_minutes, presetMinutes)
                                    },
                                )
                            },
                            modifier = Modifier.testTag("offset_preset_$presetMinutes"),
                        )
                    }
                }

                OutlinedTextField(
                    value = customOffsetInput,
                    onValueChange = { onIntent(HomeIntent.UpdateCustomOffsetInput(it)) },
                    enabled = config.isEnabled,
                    singleLine = true,
                    isError = customOffsetError != null,
                    label = { Text(text = stringResource(R.string.sheet_custom_offset_label)) },
                    supportingText = if (customOffsetError != null) {
                        { Text(text = customOffsetError.asString()) }
                    } else {
                        null
                    },
                    suffix = { Text(text = stringResource(R.string.sheet_minutes_suffix)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_offset_input"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.sheet_reminder_type_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ReminderTypeOptionCard(
                    title = stringResource(R.string.sheet_type_ring_title),
                    description = stringResource(R.string.sheet_type_ring_desc),
                    icon = Icons.Filled.NotificationsActive,
                    selected = config.reminderType == ReminderType.RING,
                    enabled = config.isEnabled,
                    onClick = { onIntent(HomeIntent.SelectReminderType(ReminderType.RING)) },
                    modifier = Modifier.testTag("reminder_type_ring_option"),
                )

                ReminderTypeOptionCard(
                    title = stringResource(R.string.sheet_type_silent_title),
                    description = stringResource(R.string.sheet_type_silent_desc),
                    icon = Icons.Filled.NotificationsPaused,
                    selected = config.reminderType == ReminderType.SILENT,
                    enabled = config.isEnabled,
                    onClick = { onIntent(HomeIntent.SelectReminderType(ReminderType.SILENT)) },
                    modifier = Modifier.testTag("reminder_type_silent_option"),
                )
            }

            if (config.reminderType == ReminderType.RING) {
                PrayerRingtoneSelectorSection(
                    ringtoneUri = config.ringtoneUri,
                    ringtoneTitle = config.ringtoneTitle,
                    enabled = config.isEnabled,
                    onPickClick = { onIntent(HomeIntent.PickPrayerRingtone) },
                    onResetClick = { onIntent(HomeIntent.ResetPrayerRingtone) },
                )
            }

            Button(
                onClick = { onIntent(HomeIntent.SaveAlarmConfig) },
                enabled = customOffsetError == null && !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_alarm_config_button"),
            ) {
                Text(
                    text = stringResource(R.string.sheet_save_button),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun ReminderTypeOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected && enabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected && enabled) 1.5.dp else 1.dp,
            color = if (selected && enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected && enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    },
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    },
                )
            }
            RadioButton(
                selected = selected,
                onClick = if (enabled) onClick else null,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun PrayerRingtoneSelectorSection(
    ringtoneUri: String?,
    ringtoneTitle: String?,
    enabled: Boolean,
    onPickClick: () -> Unit,
    onResetClick: () -> Unit,
) {
    val hasCustomRingtone = !ringtoneUri.isNullOrBlank()
    val displayTitle = when {
        !ringtoneTitle.isNullOrBlank() -> ringtoneTitle
        hasCustomRingtone -> stringResource(R.string.sheet_ringtone_custom_selected)
        else -> stringResource(R.string.sheet_ringtone_follow_global)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.sheet_ringtone_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = enabled, onClick = onPickClick)
                .testTag("sheet_ringtone_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                        },
                    )
                }
                if (hasCustomRingtone) {
                    TextButton(
                        onClick = onResetClick,
                        enabled = enabled,
                        modifier = Modifier.testTag("sheet_ringtone_reset_button"),
                    ) {
                        Text(text = stringResource(R.string.sheet_ringtone_reset_button))
                    }
                }
                OutlinedButton(
                    onClick = onPickClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("sheet_ringtone_choose_button"),
                ) {
                    Text(text = stringResource(R.string.sheet_ringtone_choose_button))
                }
            }
        }
    }
}
