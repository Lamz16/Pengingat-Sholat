package com.example.di

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import androidx.work.WorkManager
import com.example.data.system.AlarmManagerSchedulerImpl
import com.example.data.system.WorkManagerSyncSchedulerImpl
import com.example.domain.repository.AlarmScheduler
import com.example.domain.repository.ScheduleSyncScheduler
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
