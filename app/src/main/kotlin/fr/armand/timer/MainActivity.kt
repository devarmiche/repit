package fr.armand.timer

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

private val Context.settingsDataStore by preferencesDataStore("settings")

class MainActivity : ComponentActivity() {
    private val setupViewModel: SetupViewModel by viewModels {
        viewModelFactory {
            initializer { SetupViewModel(SettingsRepository(applicationContext.settingsDataStore)) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TimerTheme {
                val settings by setupViewModel.settings.collectAsStateWithLifecycle()
                settings?.let {
                    SetupScreen(
                        settings = it,
                        onSettingsChange = setupViewModel::changeSettings,
                        onStart = { setupViewModel.saveSettings(it) },
                    )
                }
            }
        }
    }
}
