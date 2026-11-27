package com.gasodoapp.gasodo.core.di

import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.database.repository.CarRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.EventRepository
import com.gasodoapp.gasodo.core.database.repository.EventRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.InspectablePartRepository
import com.gasodoapp.gasodo.core.database.repository.InspectablePartRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.InspectionRepository
import com.gasodoapp.gasodo.core.database.repository.InspectionRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.MaintenanceRepository
import com.gasodoapp.gasodo.core.database.repository.MaintenanceRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.MaintenanceServiceTypeRepository
import com.gasodoapp.gasodo.core.database.repository.MaintenanceServiceTypeRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.RefuelRepository
import com.gasodoapp.gasodo.core.database.repository.RefuelRepositoryImpl
import com.gasodoapp.gasodo.core.database.repository.SavedLocationRepository
import com.gasodoapp.gasodo.core.database.repository.SavedLocationRepositoryImpl
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryImpl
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
    abstract fun bindCarRepository(
        impl: CarRepositoryImpl
    ): CarRepository

    @Binds
    @Singleton
    abstract fun bindInspectionRepository(
        impl: InspectionRepositoryImpl
    ): InspectionRepository

    @Binds
    @Singleton
    abstract fun bindMaintenanceRepository(
        impl: MaintenanceRepositoryImpl
    ): MaintenanceRepository

    @Binds
    @Singleton
    abstract fun bindRefuelRepository(
        impl: RefuelRepositoryImpl
    ): RefuelRepository

    @Binds
    @Singleton
    abstract fun bindSavedLocationRepository(
        impl: SavedLocationRepositoryImpl
    ): SavedLocationRepository

    @Binds
    @Singleton
    abstract fun bindEventRepository(
        impl: EventRepositoryImpl
    ): EventRepository

    @Binds
    @Singleton
    abstract fun bindMaintenanceServiceTypeRepository(
        impl: MaintenanceServiceTypeRepositoryImpl
    ): MaintenanceServiceTypeRepository

    @Binds
    @Singleton
    abstract fun bindInspectablePartRepository(
        impl: InspectablePartRepositoryImpl
    ): InspectablePartRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: SettingsRepositoryImpl
    ): SettingsRepository
}