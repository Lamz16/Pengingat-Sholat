package com.lamz.di

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import androidx.work.WorkManager
import com.lamz.data.system.AlarmManagerSchedulerImpl
import com.lamz.data.system.SystemPermissionHelper
import com.lamz.data.system.WorkManagerSyncSchedulerImpl
import com.lamz.domain.repository.AlarmScheduler
import com.lamz.domain.repository.PermissionStatusRepository
import com.lamz.domain.repository.ScheduleSyncScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SystemBindingsModule {

    @Binds
    @Singleton
    abstract fun bindAlarmScheduler(
        impl: AlarmManagerSchedulerImpl,
    ): AlarmScheduler

    @Binds
    @Singleton
    abstract fun bindScheduleSyncScheduler(
        impl: WorkManagerSyncSchedulerImpl,
    ): ScheduleSyncScheduler

    @Binds
    @Singleton
    abstract fun bindPermissionStatusRepository(
        impl: SystemPermissionHelper,
    ): PermissionStatusRepository
}

@Module
@InstallIn(SingletonComponent::class)
object SystemServicesModule {

    @Provides
    @Singleton
    fun provideAlarmManager(
        @ApplicationContext context: Context,
    ): AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    @Provides
    @Singleton
    fun provideNotificationManager(
        @ApplicationContext context: Context,
    ): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Provides
    @Singleton
    fun providePowerManager(
        @ApplicationContext context: Context,
    ): PowerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)
}
