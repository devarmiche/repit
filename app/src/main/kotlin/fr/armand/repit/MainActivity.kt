// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val MILLIS_PER_SECOND = 1_000L

private val Context.settingsDataStore by preferencesDataStore("settings")

class MainActivity : ComponentActivity() {
    private val setupViewModel: SetupViewModel by viewModels {
        viewModelFactory {
            initializer { SetupViewModel(SettingsRepository(applicationContext.settingsDataStore)) }
        }
    }
    private val notificationPermissionRequest = registerForActivityResult(RequestPermission()) { startWorkout() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RepitTheme {
                val workoutState by WorkoutService.state.collectAsStateWithLifecycle()
                workoutState?.let { Workout(it) } ?: Setup()
            }
        }
    }

    @Composable
    private fun Setup() {
        val settings by setupViewModel.settings.collectAsStateWithLifecycle()
        settings?.let {
            SetupScreen(settings = it, onSettingsChange = setupViewModel::changeSettings, onStart = ::onStartClick)
        }
    }

    @Composable
    private fun Workout(state: WorkoutState) {
        // A new state restarts the clock, so a phase never shows a time read during the previous one.
        val now by key(state) {
            remember { state.displayTimes() }.collectAsStateWithLifecycle(SystemClock.elapsedRealtime())
        }
        WorkoutScreen(
            state = state,
            now = now,
            onAction = { WorkoutService.send(this, it) },
            onDismiss = WorkoutService::dismissFinishedWorkout,
        )
    }

    private fun onStartClick() {
        if (shouldRequestNotificationPermission()) {
            notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startWorkout()
        }
    }

    // After a first refusal the rationale flag turns true, and the workout starts without asking again.
    private fun shouldRequestNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

    private fun startWorkout() {
        setupViewModel.settings.value?.let {
            setupViewModel.saveSettings(it)
            WorkoutService.start(this, it)
        }
    }
}

/** Emits the current time each time the displayed second changes. */
private fun WorkoutState.displayTimes(): Flow<Long> =
    flow {
        var now = SystemClock.elapsedRealtime()
        emit(now)
        while (isRunning && phaseRemainingMillis(now) > 0) {
            delay((phaseRemainingMillis(now) - 1) % MILLIS_PER_SECOND + 1)
            now = SystemClock.elapsedRealtime()
            emit(now)
        }
    }
