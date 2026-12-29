// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.media.AudioManager
import android.os.Looper
import android.os.Vibrator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.shadows.ShadowPowerManager
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class WorkoutServiceTest {
    private val application = RuntimeEnvironment.getApplication()
    private val controller: ServiceController<WorkoutService> =
        Robolectric.buildService(WorkoutService::class.java).create()
    private val service = shadowOf(controller.get())
    private var startId = 0

    @After
    fun destroyService() {
        controller.destroy()
        WorkoutService.dismissFinishedWorkout()
    }

    private fun startWorkout(
        settings: WorkoutSettings = WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2),
    ) {
        WorkoutService.start(application, settings)
        deliverStartedIntent()
    }

    private fun send(action: WorkoutAction) {
        WorkoutService.send(application, action)
        deliverStartedIntent()
    }

    private fun deliverStartedIntent() {
        controller.get().onStartCommand(shadowOf(application).nextStartedService, 0, ++startId)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun letTimePass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    @Test
    fun `starting opens the workout with the requested settings`() {
        startWorkout(WorkoutSettings(workSeconds = 45, restSeconds = 15, rounds = 3))

        assertEquals(
            WorkoutSettings(workSeconds = 45, restSeconds = 15, rounds = 3).toPhases(),
            WorkoutService.state.value?.phases,
        )
    }

    @Test
    fun `the workout moves to the next phase on its own`() {
        startWorkout()

        letTimePass(seconds = 6)

        assertEquals(
            PhaseType.WORK,
            WorkoutService.state.value
                ?.currentPhase
                ?.type,
        )
    }

    @Test
    fun `a paused workout does not move`() {
        startWorkout()
        send(WorkoutAction.PAUSE)

        letTimePass(seconds = 600)

        assertEquals(
            PhaseType.PREPARATION,
            WorkoutService.state.value
                ?.currentPhase
                ?.type,
        )
    }

    @Test
    fun `a resumed workout moves again`() {
        startWorkout()
        send(WorkoutAction.PAUSE)
        letTimePass(seconds = 600)
        send(WorkoutAction.RESUME)

        letTimePass(seconds = 6)

        assertEquals(
            PhaseType.WORK,
            WorkoutService.state.value
                ?.currentPhase
                ?.type,
        )
    }

    @Test
    fun `the wake lock is held while running`() {
        startWorkout()

        letTimePass(seconds = 10)

        assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun `the wake lock is released during a pause`() {
        startWorkout()

        send(WorkoutAction.PAUSE)

        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun `the wake lock is taken again after a pause`() {
        startWorkout()
        send(WorkoutAction.PAUSE)

        send(WorkoutAction.RESUME)

        assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun `stopping releases the wake lock and stops the service`() {
        startWorkout()

        send(WorkoutAction.STOP)

        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
        assertTrue(service.isStoppedBySelf)
        assertNull(WorkoutService.state.value)
    }

    @Test
    fun `the end releases the wake lock and stops the service`() {
        startWorkout()

        letTimePass(seconds = 5 + 50 + 2)

        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
        assertTrue(service.isStoppedBySelf)
    }

    @Test
    fun `the service outlives the end until the final signal is over`() {
        startWorkout()

        letTimePass(seconds = 5 + 50 + 1)

        assertFalse(service.isStoppedBySelf)
    }

    @Test
    fun `the end stays visible after the service is destroyed`() {
        startWorkout()
        letTimePass(seconds = 60)

        controller.get().onDestroy()

        assertTrue(WorkoutService.state.value?.isFinished == true)
    }

    @Test
    fun `a phase change vibrates`() {
        startWorkout()

        letTimePass(seconds = 5)

        assertTrue(shadowOf(application.getSystemService(Vibrator::class.java)).isVibrating)
    }

    @Test
    fun `a countdown beep does not vibrate`() {
        startWorkout()

        letTimePass(seconds = 4)

        assertFalse(shadowOf(application.getSystemService(Vibrator::class.java)).isVibrating)
    }

    @Test
    fun `a signal asks other applications to lower their volume`() {
        startWorkout()

        letTimePass(seconds = 2)

        val focusRequest = shadowOf(application.getSystemService(AudioManager::class.java)).lastAudioFocusRequest
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK, focusRequest.durationHint)
    }

    @Test
    fun `the audio focus is given back after a signal`() {
        startWorkout()
        val audioManager = shadowOf(application.getSystemService(AudioManager::class.java))
        letTimePass(seconds = 2)
        assertNull(audioManager.lastAbandonedAudioFocusRequest)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))

        assertNotNull(audioManager.lastAbandonedAudioFocusRequest)
    }
}
