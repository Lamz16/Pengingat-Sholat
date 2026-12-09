package com.lamz.domain.repository

import com.lamz.domain.model.PermissionSnapshot

interface PermissionStatusRepository {
    fun getPermissionSnapshot(): PermissionSnapshot
    fun hasNotificationPermission(): Boolean
}
