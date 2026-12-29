// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val LOG_TAG = "Repit"
private const val WAKE_LOCK_TAG = "repit:workout"
private const val EXTRA_WORK_SECONDS = "work_seconds"
private const val EXTRA_REST_SECONDS = "rest_seconds"
private const val EXTRA_ROUNDS = "rounds"

// Android silences an application in the background as soon as its foreground service stops.
private const val FINISH_SIGNAL_MARGIN_MILLIS = 300L
private const val WAKE_LOCK_MARGIN_MILLIS = 60_000L

// The system animates the countdown: only the progress bar needs these updates.
private const val NOTIFICATION_REFRESH_MILLIS = 5_000L

enum class WorkoutAction { START, PAUSE, RESUME, PREVIOUS_PHASE, NEXT_PHASE, STOP }

class WorkoutService : Service() {
    private val scope = MainScope()
    private val clock = Clock(SystemClock::elapsedRealtime)
    private val signalPlayer by lazy { AndroidSignalPlayer(this) }
    private val engine by lazy { WorkoutEngine(clock, signalPlayer) }
    private val notifier by lazy { WorkoutNotifier(this) }
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .apply { setReferenceCounted(false) }
    }
    private var eventLoop: Job? = null
    private var notifiedState: WorkoutState? = null
    private var nextNotificationTime = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent,
        flags: Int,
        startId: Int,
    ): Int {
        eventLoop?.cancel()
        when (WorkoutAction.valueOf(checkNotNull(intent.action))) {
            WorkoutAction.START -> engine.start(intent.toWorkoutSettings())
            WorkoutAction.PAUSE -> engine.pause()
            WorkoutAction.RESUME -> engine.resume()
            WorkoutAction.PREVIOUS_PHASE -> engine.skipPhases(-1)
            WorkoutAction.NEXT_PHASE -> engine.skipPhases(1)
            WorkoutAction.STOP -> engine.stop()
        }
        publishState()
        eventLoop =
            scope.launch {
                playWorkout()
                wakeLock.release()
                if (engine.state?.isPaused != true) stopSelf(startId)
            }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock.release()
        signalPlayer.release()
        if (engine.state?.isFinished != true) mutableState.value = null
    }

    private suspend fun playWorkout() {
        while (true) {
            val state = engine.state?.takeIf { it.isRunning } ?: break
            delay(minOf(state.nextEventTime, nextNotificationTime) - clock.elapsedRealtime())
            engine.advance()
            publishState()
        }
        if (engine.state?.isFinished == true) delay(Signal.FINISH.durationMillis + FINISH_SIGNAL_MARGIN_MILLIS)
    }

    private fun publishState() {
        val state = engine.state
        if (BuildConfig.DEBUG) state?.let(::logPhaseChange)
        mutableState.value = state
        if (state == null) return
        if (state.isRunning) {
            wakeLock.acquire(state.phaseRemainingMillis(clock.elapsedRealtime()) + WAKE_LOCK_MARGIN_MILLIS)
        }
        updateNotification(state)
    }

    private fun updateNotification(state: WorkoutState) {
        val now = clock.elapsedRealtime()
        // A countdown beep changes the state but nothing in the notification.
        val visibleState = state.copy(countdownBeepsLeft = 0)
        if (visibleState == notifiedState && now < nextNotificationTime) return
        notifiedState = visibleState
        nextNotificationTime = now + NOTIFICATION_REFRESH_MILLIS
        ServiceCompat.startForeground(
            this,
            WorkoutNotifier.NOTIFICATION_ID,
            notifier.build(state, now),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            },
        )
    }

    private fun logPhaseChange(state: WorkoutState) {
        val previousState = mutableState.value
        if (previousState?.phaseIndex == state.phaseIndex && previousState.isFinished == state.isFinished) return
        val plannedTime = state.phaseDeadline - if (state.isFinished) 0 else state.currentPhase.durationMillis
        val label = if (state.isFinished) "FINISHED" else "${state.currentPhase.type} ${state.currentPhase.round}"
        val now = clock.elapsedRealtime()
        Log.d(LOG_TAG, "$label elapsedRealtime=$now planned=$plannedTime late=${now - plannedTime} ms")
    }

    companion object {
        private val mutableState = MutableStateFlow<WorkoutState?>(null)

        /** The current workout, or null. It outlives the service so that the end stays visible. */
        val state: StateFlow<WorkoutState?> = mutableState.asStateFlow()

        fun start(
            context: Context,
            settings: WorkoutSettings,
        ) {
            val intent =
                intent(context, WorkoutAction.START)
                    .putExtra(EXTRA_WORK_SECONDS, settings.workSeconds)
                    .putExtra(EXTRA_REST_SECONDS, settings.restSeconds)
                    .putExtra(EXTRA_ROUNDS, settings.rounds)
            ContextCompat.startForegroundService(context, intent)
        }

        fun send(
            context: Context,
            action: WorkoutAction,
        ) {
            context.startService(intent(context, action))
        }

        fun dismissFinishedWorkout() {
            if (mutableState.value?.isFinished == true) mutableState.value = null
        }

        fun intent(
            context: Context,
            action: WorkoutAction,
        ): Intent = Intent(context, WorkoutService::class.java).setAction(action.name)

        private fun Intent.toWorkoutSettings() =
            WorkoutSettings(
                workSeconds = getIntExtra(EXTRA_WORK_SECONDS, 0),
                restSeconds = getIntExtra(EXTRA_REST_SECONDS, 0),
                rounds = getIntExtra(EXTRA_ROUNDS, 0),
            )
    }
}
