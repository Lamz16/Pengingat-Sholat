package com.example.domain.repository

interface ScheduleSyncScheduler {
    fun scheduleDailyNightSync()

    fun enqueueOneTimeImmediateSync()

    fun cancelDailySync()
}
