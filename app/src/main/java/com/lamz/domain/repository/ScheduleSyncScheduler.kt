package com.lamz.domain.repository

interface ScheduleSyncScheduler {
    fun scheduleDailyNightSync()

    fun enqueueOneTimeImmediateSync()

    fun cancelDailySync()
}
