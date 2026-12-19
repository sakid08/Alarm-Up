package com.alarmup.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.alarmup.app.data.repository.PreferencesRepositoryImpl
import com.alarmup.app.domain.repository.PreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.settings by preferencesDataStore("settings")

@Module
@InstallIn(SingletonComponent::class)
abstract class DataStoreModule {
    @Binds abstract fun preferences(impl: PreferencesRepositoryImpl): PreferencesRepository

    companion object {
        @Provides @Singleton
        fun store(@ApplicationContext context: Context): DataStore<Preferences> = context.settings
    }
}
