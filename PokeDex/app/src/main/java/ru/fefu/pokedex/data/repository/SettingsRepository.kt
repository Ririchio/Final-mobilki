package ru.fefu.pokedex.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ru.fefu.pokedex.data.model.AppSettings

class SettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    fun observeSettings(): Flow<AppSettings> {
        return dataStore.data
            .map { preferences ->
                AppSettings(
                    listLimit = (preferences[LIST_LIMIT_KEY] ?: 150).coerceIn(50, 300)
                )
            }
            .distinctUntilChanged()
    }

    suspend fun setListLimit(limit: Int) {
        dataStore.edit { preferences ->
            preferences[LIST_LIMIT_KEY] = limit.coerceIn(50, 300)
        }
    }
}

private val LIST_LIMIT_KEY = intPreferencesKey("list_limit")