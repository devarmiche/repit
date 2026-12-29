// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SetupViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val mutableSettings = MutableStateFlow<WorkoutSettings?>(null)

    /** Null until the last used settings are loaded. */
    val settings: StateFlow<WorkoutSettings?> = mutableSettings.asStateFlow()

    init {
        viewModelScope.launch { mutableSettings.value = settingsRepository.load() }
    }

    fun changeSettings(settings: WorkoutSettings) {
        mutableSettings.value = settings
    }

    fun saveSettings(settings: WorkoutSettings) {
        viewModelScope.launch { settingsRepository.save(settings) }
    }
}
