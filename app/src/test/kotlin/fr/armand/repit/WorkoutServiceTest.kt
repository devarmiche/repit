// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.media.AudioManager
import android.os.Vibrator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager

// The oldest supported version takes other branches for vibrations and service types.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 37])
class WorkoutServiceTest {
    private val application = RuntimeEnvironment.getApplication()

    @get:Rule
    val workout = WorkoutServiceRule()

    @Test
    fun `starting opens the workout with the requested settings`() {
        workout.start(WorkoutSettings(workSeconds = 45, restSeconds = 15, rounds = 3))

        assertEquals(
            WorkoutSettings(workSeconds = 45, restSeconds = 15, rounds = 3).toPhases(),
            WorkoutService.state.value?.phases,
        )
    }

    @Test
    fun `the workout moves to the next phase on its own`() {
        workout.start()

        workout.letTimePass(seconds = 6)

        assertEquals(
            PhaseType.WORK,
            WorkoutService.state.value
                ?.currentPhase
                ?.type,
        )
    }

    @Test
    fun `a paused workout does not move`() {
        workout.start()
        workout.send(WorkoutAction.PAUSE)

        workout.letTimePass(seconds = 600)

        assertEquals(
            PhaseType.PREPARATION,
            WorkoutService.state.value
                ?.currentPhase
                ?.type,
        )
    }

    @Test
    fun `a resumed workout moves again`() {
        workout.start()
        workout.send(WorkoutAction.PAUSE)
        workout.letTimePass(seconds = 600)
        workout.send(WorkoutAction.RESUME)

        workout.letTimePass(seconds = 6)

        assertEquals(
            PhaseType.WORK,
            WorkoutService.state.value
                ?.currentPhase
                ?.type,
        )
    }

    @Test
    fun `a skipped phase leads to the following one on its own`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2))
        workout.send(WorkoutAction.NEXT_PHASE)
        workout.send(WorkoutAction.NEXT_PHASE)
        workout.send(WorkoutAction.PREVIOUS_PHASE)

        workout.letTimePass(seconds = 21)

        assertEquals(
            Phase(PhaseType.REST, round = 1, durationMillis = 10_000),
            WorkoutService.state.value?.currentPhase,
        )
    }

    @Test
    fun `the wake lock is held while running`() {
        workout.start()

        workout.letTimePass(seconds = 10)

        assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun `the wake lock is released during a pause`() {
        workout.start()

        workout.send(WorkoutAction.PAUSE)

        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun `the wake lock is taken again after a pause`() {
        workout.start()
        workout.send(WorkoutAction.PAUSE)

        workout.send(WorkoutAction.RESUME)

        assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun `stopping releases the wake lock and stops the service`() {
        workout.start()

        workout.send(WorkoutAction.STOP)

        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
        assertTrue(workout.shadowService.isStoppedBySelf)
        assertNull(WorkoutService.state.value)
    }

    @Test
    fun `the end releases the wake lock and stops the service`() {
        workout.start()

        workout.letTimePass(seconds = 5 + 50 + 2)

        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
        assertTrue(workout.shadowService.isStoppedBySelf)
    }

    @Test
    fun `the service outlives the end until the final signal is over`() {
        workout.start()

        workout.letTimePass(seconds = 5 + 50 + 1)

        assertFalse(workout.shadowService.isStoppedBySelf)
    }

    @Test
    fun `the end stays visible after the service is destroyed`() {
        workout.start()
        workout.letTimePass(seconds = 60)

        workout.destroy()

        assertTrue(WorkoutService.state.value?.isFinished == true)
    }

    @Test
    fun `a phase change vibrates`() {
        workout.start()

        workout.letTimePass(seconds = 5)

        assertTrue(shadowOf(application.getSystemService(Vibrator::class.java)).isVibrating)
    }

    @Test
    fun `a countdown beep does not vibrate`() {
        workout.start()

        workout.letTimePass(seconds = 4)

        assertFalse(shadowOf(application.getSystemService(Vibrator::class.java)).isVibrating)
    }

    @Test
    fun `a signal asks other applications to lower their volume`() {
        workout.start()

        workout.letTimePass(seconds = 2)

        val focusRequest = shadowOf(application.getSystemService(AudioManager::class.java)).lastAudioFocusRequest
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK, focusRequest.durationHint)
    }

    @Test
    fun `the audio focus is given back after a signal`() {
        workout.start()
        val audioManager = shadowOf(application.getSystemService(AudioManager::class.java))
        workout.letTimePass(seconds = 2)
        assertNull(audioManager.lastAbandonedAudioFocusRequest)

        workout.letTimePass(milliseconds = 500)

        assertNotNull(audioManager.lastAbandonedAudioFocusRequest)
    }
}
