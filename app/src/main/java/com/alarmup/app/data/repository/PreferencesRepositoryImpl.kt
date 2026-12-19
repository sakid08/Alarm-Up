package com.alarmup.app.data.repository

import com.alarmup.app.data.local.prefs.PreferencesDataSource
import com.alarmup.app.domain.model.AppPreferences
import com.alarmup.app.domain.repository.PreferencesRepository
import javax.inject.Inject

class PreferencesRepositoryImpl @Inject constructor(
    private val source: PreferencesDataSource,
) : PreferencesRepository {
    override val preferences = source.preferences
    override suspend fun update(transform: (AppPreferences) -> AppPreferences) = source.update(transform)
}
