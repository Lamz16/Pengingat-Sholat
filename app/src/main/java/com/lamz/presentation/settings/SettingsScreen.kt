package com.lamz.presentation.settings

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lamz.R

@Composable
fun SettingsRouteScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLocationPicker: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onIntent(SettingsIntent.NotificationPermissionResult(granted))
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = extractPickedRingtoneUri(result.data)
            val title = pickedUri?.let { uri ->
                try {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                } catch (_: Exception) {
                    null
                }
            }
            viewModel.onIntent(
                SettingsIntent.RingtoneSelected(
                    uri = pickedUri?.toString(),
                    title = title,
                ),
            )
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(SettingsIntent.RefreshPermissions)
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                SettingsEffect.NavigateBack -> onNavigateBack()
                SettingsEffect.NavigateToLocationPicker -> onNavigateToLocationPicker()
                is SettingsEffect.LaunchRingtonePicker -> {
                    val pickerIntent = createAlarmRingtonePickerIntent(
                        context = context,
                        currentUri = effect.currentUri,
                    )
                    try {
                        ringtonePickerLauncher.launch(pickerIntent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.settings_ringtone_picker_unavailable),
                        )
                    }
                }
                SettingsEffect.RequestPostNotificationsPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        launchSettingsIntent(
                            context = context,
                            primaryIntent = createAppNotificationSettingsIntent(context),
                        )
                    }
                }
                SettingsEffect.OpenAppNotificationSettings -> {
                    launchSettingsIntent(
                        context = context,
                        primaryIntent = createAppNotificationSettingsIntent(context),
                    )
                }
                SettingsEffect.OpenExactAlarmSettings -> {
                    launchSettingsIntent(
                        context = context,
                        primaryIntent = createExactAlarmSettingsIntent(context),
                    )
                }
                SettingsEffect.OpenFullScreenIntentSettings -> {
                    launchSettingsIntent(
                        context = context,
                        primaryIntent = createFullScreenIntentSettingsIntent(context),
                        fallbackIntent = createAppNotificationSettingsIntent(context),
                    )
                }
                SettingsEffect.OpenBatteryOptimizationSettings -> {
                    launchSettingsIntent(
                        context = context,
                        primaryIntent = createIgnoreBatteryOptimizationIntent(context),
                        fallbackIntent = createBatteryOptimizationListIntent(),
                    )
                }
                is SettingsEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message.asString(context))
                }
            }
        }
    }

    SettingsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onIntent(SettingsIntent.NavigateBack) },
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
            )
        },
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
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item(key = "location_section", contentType = "settings_section") {
                    SettingsSectionCard(
                        title = stringResource(R.string.settings_section_location),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.location?.city
                                        ?: stringResource(R.string.settings_location_unset_city),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = state.location?.province
                                        ?: stringResource(R.string.settings_location_unset_province),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { onIntent(SettingsIntent.OpenChangeLocation) },
                                modifier = Modifier.testTag("change_location_button"),
                            ) {
                                Text(text = stringResource(R.string.settings_change_location_button))
                            }
                        }
                    }
                }

                item(key = "sound_section", contentType = "settings_section") {
                    SettingsSectionCard(
                        title = stringResource(R.string.settings_section_sound),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onIntent(SettingsIntent.OpenRingtonePicker) }
                                .padding(16.dp)
                                .testTag("ringtone_picker_row"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_ringtone_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = state.ringtonePreference.title
                                        ?: stringResource(R.string.settings_ringtone_default),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { onIntent(SettingsIntent.OpenRingtonePicker) },
                                modifier = Modifier.testTag("change_ringtone_button"),
                            ) {
                                Text(text = stringResource(R.string.settings_ringtone_change_button))
                            }
                        }
                    }
                }

                item(key = "permissions_section", contentType = "settings_section") {
                    val perms = state.permissionSnapshot
                    SettingsSectionCard(
                        title = stringResource(R.string.settings_section_permissions),
                    ) {
                        PermissionRowItem(
                            icon = Icons.Filled.Notifications,
                            title = stringResource(R.string.settings_perm_notif_title),
                            description = stringResource(R.string.settings_perm_notif_desc),
                            isGranted = perms.notificationsGranted,
                            onClick = { onIntent(SettingsIntent.HandleNotificationPermissionClick) },
                            modifier = Modifier.testTag("permission_notifications_row"),
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PermissionRowItem(
                            icon = Icons.Filled.Alarm,
                            title = stringResource(R.string.settings_perm_exact_title),
                            description = stringResource(R.string.settings_perm_exact_desc),
                            isGranted = perms.exactAlarmGranted,
                            onClick = { onIntent(SettingsIntent.OpenExactAlarmSettings) },
                            modifier = Modifier.testTag("permission_exact_alarm_row"),
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PermissionRowItem(
                            icon = Icons.Filled.Fullscreen,
                            title = stringResource(R.string.settings_perm_fullscreen_title),
                            description = stringResource(R.string.settings_perm_fullscreen_desc),
                            isGranted = perms.fullScreenIntentGranted,
                            onClick = { onIntent(SettingsIntent.OpenFullScreenIntentSettings) },
                            modifier = Modifier.testTag("permission_fullscreen_row"),
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PermissionRowItem(
                            icon = Icons.Filled.BatteryChargingFull,
                            title = stringResource(R.string.settings_perm_battery_title),
                            description = stringResource(R.string.settings_perm_battery_desc),
                            isGranted = perms.batteryOptimizationIgnored,
                            onClick = { onIntent(SettingsIntent.OpenBatteryOptimizationSettings) },
                            modifier = Modifier.testTag("permission_battery_row"),
                        )
                    }
                }

                item(key = "sync_section", contentType = "settings_section") {
                    SettingsSectionCard(
                        title = stringResource(R.string.settings_section_sync),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_auto_sync_info),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            val lastSyncLabel = state.lastSyncFormatted?.let {
                                stringResource(R.string.settings_last_sync_prefix, it)
                            } ?: stringResource(R.string.settings_last_sync_never)

                            Text(
                                text = lastSyncLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { onIntent(SettingsIntent.SyncNow) },
                                    enabled = !state.isSyncing,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sync_now_button"),
                                ) {
                                    if (state.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Sync,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.settings_sync_now_button))
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { onIntent(SettingsIntent.RescheduleAlarmsNow) },
                                enabled = !state.isRescheduling,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reschedule_alarms_button"),
                            ) {
                                if (state.isRescheduling) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.ScheduleSend,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.settings_reschedule_button))
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isGranted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isGranted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = if (isGranted) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Filled.WarningAmber
                    },
                    contentDescription = null,
                    tint = if (isGranted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isGranted) {
                        stringResource(R.string.settings_status_granted)
                    } else {
                        stringResource(R.string.settings_status_needed)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                )
            }
        }
    }
}

private fun launchSettingsIntent(
    context: Context,
    primaryIntent: Intent,
    fallbackIntent: Intent? = null,
) {
    try {
        context.startActivity(primaryIntent)
    } catch (_: ActivityNotFoundException) {
        fallbackIntent?.let { fallback ->
            try {
                context.startActivity(fallback)
            } catch (_: ActivityNotFoundException) {
                // No system activity available to handle fallback settings intent
            }
        }
    }
}

private fun createAppNotificationSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        createAppDetailsSettingsIntent(context)
    }

private fun createExactAlarmSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        createAppDetailsSettingsIntent(context)
    }

private fun createFullScreenIntentSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        createAppNotificationSettingsIntent(context)
    }

@SuppressLint("BatteryLife")
private fun createIgnoreBatteryOptimizationIntent(context: Context): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

private fun createBatteryOptimizationListIntent(): Intent =
    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

private fun createAppDetailsSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

private fun createAlarmRingtonePickerIntent(
    context: Context,
    currentUri: String?,
): Intent {
    val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    val existingUri = currentUri?.let { raw ->
        try {
            Uri.parse(raw)
        } catch (_: Exception) {
            null
        }
    } ?: defaultAlarmUri

    return Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
        putExtra(
            RingtoneManager.EXTRA_RINGTONE_TITLE,
            context.getString(R.string.settings_ringtone_picker_title),
        )
        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
        putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultAlarmUri)
        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
    }
}

private fun extractPickedRingtoneUri(data: Intent?): Uri? {
    if (data == null) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
    }
}
