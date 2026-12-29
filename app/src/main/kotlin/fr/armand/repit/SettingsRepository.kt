// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.first

class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun load(): WorkoutSettings {
        val preferences = dataStore.data.first()
        return Setting.entries.fold(WorkoutSettings()) { settings, setting ->
            preferences[setting.key]?.let { settings.with(setting, it) } ?: settings
        }
    }

    suspend fun save(settings: WorkoutSettings) {
        dataStore.edit { preferences ->
            Setting.entries.forEach { preferences[it.key] = settings[it] }
        }
    }

    private val Setting.key
        get() =
            when (this) {
                Setting.WORK -> intPreferencesKey("work_seconds")
                Setting.REST -> intPreferencesKey("rest_seconds")
                Setting.ROUNDS -> intPreferencesKey("rounds")
            }
}
