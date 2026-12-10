package com.lamz.presentation.home

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lamz.R
import com.lamz.domain.model.DailyPrayerSchedule
import com.lamz.domain.model.PrayerName
import com.lamz.domain.model.PrayerScheduleItem
import com.lamz.domain.model.ReminderType
import com.lamz.presentation.common.createAlarmRingtonePickerIntent
import com.lamz.presentation.common.extractPickedRingtoneUri
import com.lamz.presentation.common.resolveRingtoneTitle
import com.lamz.ui.theme.AlarmAccentGold
import com.lamz.ui.theme.AlarmDeepEmerald
import com.lamz.ui.theme.AlarmMidnight
import com.lamz.ui.theme.MonoTimeFontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.format.DateTimeFormatter

private val HOME_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun HomeRouteScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToLocationPicker: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = extractPickedRingtoneUri(result.data)
            val title = resolveRingtoneTitle(context, pickedUri)
            viewModel.onIntent(
                HomeIntent.PrayerRingtoneSelected(
                    uri = pickedUri?.toString(),
                    title = title,
                ),
            )
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(HomeIntent.RefreshPermissions)
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToSettings -> onNavigateToSettings()
                HomeEffect.NavigateToLocationPicker -> onNavigateToLocationPicker()
                is HomeEffect.LaunchRingtonePicker -> {
                    val pickerIntent = createAlarmRingtonePickerIntent(
                        context = context,
                        currentUri = effect.currentUri,
                        pickerTitle = context.getString(
                            R.string.sheet_ringtone_picker_title,
                            effect.prayerDisplayName,
                        ),
                    )
                    try {
                        ringtonePickerLauncher.launch(pickerIntent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.settings_ringtone_picker_unavailable),
                        )
                    }
                }
                is HomeEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message.asString(context))
                }
            }
        }
    }

    HomeScreen(
        state = state,
        countdownTextFlow = viewModel.countdownText,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
    countdownTextFlow: StateFlow<String> = remember { MutableStateFlow("") },
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "header", contentType = "header") {
                    HomeTopHeader(
                        dateLabel = state.dateLabel,
                        locationLabel = state.location?.displayLabel
                            ?: stringResource(R.string.home_select_location_fallback),
                        isSyncing = state.isSyncing,
                        onLocationClick = { onIntent(HomeIntent.OpenLocationPicker) },
                        onRefreshClick = { onIntent(HomeIntent.RefreshSchedule) },
                        onSettingsClick = { onIntent(HomeIntent.OpenSettings) },
                    )
                }

                if (!state.permissionSnapshot.allCriticalPermissionsGranted) {
                    item(key = "permission_warning", contentType = "permission_warning") {
                        PermissionWarningBanner(
                            onFixClick = { onIntent(HomeIntent.OpenSettings) },
                        )
                    }
                }

                item(key = "hero_card", contentType = "hero_card") {
                    NextPrayerHeroCard(
                        nextPrayer = state.nextPrayer,
                        countdownTextFlow = countdownTextFlow,
                        schedule = state.schedule,
                    )
                }

                if (state.schedule == null) {
                    item(key = "empty_schedule", contentType = "empty_schedule") {
                        EmptyScheduleCard(
                            isSyncing = state.isSyncing,
                            onSyncClick = { onIntent(HomeIntent.RefreshSchedule) },
                        )
                    }
                } else {
                    item(key = "section_title", contentType = "section_title") {
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_section_today_schedule),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.home_section_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    items(
                        items = state.prayerItems,
                        key = { it.prayerTime.prayerName.name },
                        contentType = { "prayer_card" },
                    ) { item ->
                        PrayerScheduleCard(
                            item = item,
                            onCardClick = { onIntent(HomeIntent.OpenAlarmConfigSheet(item)) },
                            onToggleChange = { enabled ->
                                onIntent(
                                    HomeIntent.TogglePrayerAlarm(
                                        config = item.alarmConfig,
                                        enabled = enabled,
                                    ),
                                )
                            },
                        )
                    }
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    val editingConfig = state.editingConfig
    if (editingConfig != null) {
        AlarmConfigBottomSheet(
            config = editingConfig,
            prayerTime = state.editingPrayerTime,
            customOffsetInput = state.customOffsetInput,
            customOffsetError = state.customOffsetError,
            isSaving = state.isSavingConfig,
            onIntent = onIntent,
        )
    }
}

@Composable
private fun HomeTopHeader(
    dateLabel: String,
    locationLabel: String,
    isSyncing: Boolean,
    onLocationClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onLocationClick)
                    .testTag("home_location_chip"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = stringResource(R.string.cd_change_location),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = locationLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onRefreshClick,
                enabled = !isSyncing,
                modifier = Modifier.testTag("home_refresh_button"),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_schedule),
                    )
                }
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("home_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                )
            }
        }
    }
}

@Composable
private fun PermissionWarningBanner(
    onFixClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_permission_warning_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.home_permission_warning_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            TextButton(
                onClick = onFixClick,
                modifier = Modifier.testTag("home_fix_permission_button"),
            ) {
                Text(
                    text = stringResource(R.string.home_permission_fix_action),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun NextPrayerHeroCard(
    nextPrayer: PrayerScheduleItem?,
    countdownTextFlow: StateFlow<String>,
    schedule: DailyPrayerSchedule?,
) {
    val countdownText by countdownTextFlow.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_sanctuary_hero_1796796808759),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            AlarmMidnight.copy(alpha = 0.92f),
                            AlarmDeepEmerald.copy(alpha = 0.78f),
                            AlarmDeepEmerald.copy(alpha = 0.35f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = AlarmAccentGold.copy(alpha = 0.18f),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_next_prayer_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = AlarmAccentGold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }

            if (nextPrayer != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = nextPrayer.prayerTime.prayerName.displayName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                        )
                        Text(
                            text = nextPrayer.prayerTime.formattedTime,
                            fontFamily = MonoTimeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 42.sp,
                            lineHeight = 46.sp,
                            color = AlarmAccentGold,
                        )
                    }

                    if (countdownText.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.38f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AlarmAccentGold.copy(alpha = 0.35f)),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "Menuju adzan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                )
                                Text(
                                    text = countdownText,
                                    fontFamily = MonoTimeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.home_all_passed_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.home_all_passed_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
            }

            if (schedule != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReferenceTimeChip(
                        label = stringResource(R.string.home_imsak),
                        time = schedule.imsak.format(HOME_TIME_FORMATTER),
                        modifier = Modifier.weight(1f),
                    )
                    ReferenceTimeChip(
                        label = stringResource(R.string.home_terbit),
                        time = schedule.terbit.format(HOME_TIME_FORMATTER),
                        modifier = Modifier.weight(1f),
                    )
                    ReferenceTimeChip(
                        label = stringResource(R.string.home_dhuha),
                        time = schedule.dhuha.format(HOME_TIME_FORMATTER),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceTimeChip(
    label: String,
    time: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
            )
            Text(
                text = time,
                fontFamily = MonoTimeFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerScheduleCard(
    item: PrayerScheduleItem,
    onCardClick: () -> Unit,
    onToggleChange: (Boolean) -> Unit,
) {
    val config = item.alarmConfig
    val isNext = item.isNext
    val containerColor = when {
        isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isNext -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val summaryText = when {
        !config.isEnabled -> stringResource(R.string.home_reminder_disabled)
        else -> {
            val modeText = if (config.reminderType == ReminderType.RING) {
                stringResource(R.string.home_mode_ring)
            } else {
                stringResource(R.string.home_mode_silent)
            }
            val offsetText = if (config.offsetMinutesBefore == 0) {
                stringResource(R.string.home_offset_exact_label)
            } else {
                stringResource(
                    R.string.home_offset_before_format,
                    config.offsetMinutesBefore,
                    item.triggerTime.format(HOME_TIME_FORMATTER),
                )
            }
            stringResource(R.string.home_summary_format, modeText, offsetText)
        }
    }

    val reminderIcon = when {
        !config.isEnabled -> Icons.Filled.NotificationsOff
        config.reminderType == ReminderType.RING -> Icons.Filled.NotificationsActive
        else -> Icons.Filled.NotificationsPaused
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(if (isNext) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .testTag("prayer_card_${item.prayerTime.prayerName.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isNext) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
            ) {
                Icon(
                    imageVector = prayerIcon(item.prayerTime.prayerName),
                    contentDescription = null,
                    tint = if (isNext) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.prayerTime.prayerName.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (isNext) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_next_badge_short),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = reminderIcon,
                        contentDescription = null,
                        tint = if (config.isEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = item.prayerTime.formattedTime,
                fontFamily = MonoTimeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (item.isPassed && !isNext) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = config.isEnabled,
                onCheckedChange = onToggleChange,
                modifier = Modifier.testTag(
                    "prayer_switch_${item.prayerTime.prayerName.name.lowercase()}",
                ),
            )
        }
    }
}

@Composable
private fun EmptyScheduleCard(
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.home_empty_schedule_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.home_empty_schedule_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onSyncClick,
                enabled = !isSyncing,
                modifier = Modifier.testTag("home_empty_sync_button"),
            ) {
                Text(text = stringResource(R.string.home_sync_now))
            }
        }
    }
}

private fun prayerIcon(prayerName: PrayerName): ImageVector = when (prayerName) {
    PrayerName.SUBUH -> Icons.Filled.WbTwilight
    PrayerName.DZUHUR -> Icons.Filled.WbSunny
    PrayerName.ASHAR -> Icons.Filled.LightMode
    PrayerName.MAGHRIB -> Icons.Filled.NightsStay
    PrayerName.ISYA -> Icons.Filled.Bedtime
}
