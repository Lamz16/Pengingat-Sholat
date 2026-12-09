package com.example.di

import com.example.data.repository.LocationRepositoryImpl
import com.example.data.repository.PrayerRepositoryImpl
import com.example.domain.repository.LocationRepository
import com.example.domain.repository.PrayerRepository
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
}
