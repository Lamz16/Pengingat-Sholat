package com.lamz.di

import com.lamz.data.repository.AlarmSoundRepositoryImpl
import com.lamz.data.repository.LocationRepositoryImpl
import com.lamz.data.repository.PrayerRepositoryImpl
import com.lamz.domain.repository.AlarmSoundRepository
import com.lamz.domain.repository.LocationRepository
import com.lamz.domain.repository.PrayerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        impl: LocationRepositoryImpl,
    ): LocationRepository

    @Binds
    @Singleton
    abstract fun bindPrayerRepository(
        impl: PrayerRepositoryImpl,
    ): PrayerRepository

    @Binds
    @Singleton
    abstract fun bindAlarmSoundRepository(
        impl: AlarmSoundRepositoryImpl,
    ): AlarmSoundRepository
}
