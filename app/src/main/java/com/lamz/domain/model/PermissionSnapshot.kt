package com.lamz.domain.model

data class PermissionSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val batteryOptimizationIgnored: Boolean,
) {
    val allCriticalPermissionsGranted: Boolean
        get() = notificationsGranted && exactAlarmGranted && fullScreenIntentGranted
}
