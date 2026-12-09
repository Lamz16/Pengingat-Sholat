package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.PengingatSholatDatabase
import com.example.data.local.dao.PrayerAlarmConfigDao
import com.example.data.local.dao.PrayerScheduleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): PengingatSholatDatabase = Room.databaseBuilder(
        context,
        PengingatSholatDatabase::class.java,
        PengingatSholatDatabase.DATABASE_NAME,
    )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    @Provides
    @Singleton
    fun providePrayerScheduleDao(
        database: PengingatSholatDatabase,
    ): PrayerScheduleDao = database.prayerScheduleDao()

    @Provides
    @Singleton
    fun providePrayerAlarmConfigDao(
        database: PengingatSholatDatabase,
    ): PrayerAlarmConfigDao = database.prayerAlarmConfigDao()
}
