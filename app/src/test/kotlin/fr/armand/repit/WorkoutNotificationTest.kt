// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.app.Notification
import android.app.NotificationManager
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.ProgressStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val WALL_CLOCK_MILLIS = 1_800_000_000_000

@RunWith(RobolectricTestRunner::class)
class WorkoutNotificationTest {
    @get:Rule
    val workout = WorkoutServiceRule()

    private val notification: Notification
        get() = workout.shadowService.lastForegroundNotification

    // The end of the countdown is a wall clock time, so these tests need a fixed one.
    private val clock = FakeClock()
    private val engine = WorkoutEngine(clock, FakeSignalPlayer())

    private fun buildNotification() =
        WorkoutNotifier(RuntimeEnvironment.getApplication(), currentTimeMillis = { WALL_CLOCK_MILLIS })
            .build(checkNotNull(engine.state), clock.now)

    private val title get() = NotificationCompat.getContentTitle(notification)
    private val text get() = NotificationCompat.getContentText(notification)
    private val actionTitles get() = notification.actions.map { it.title.toString() }
    private val progressStyle
        get() = NotificationCompat.Style.extractStyleFromNotification(notification) as ProgressStyle

    @Test
    fun `the preparation announces the first work`() {
        workout.start(WorkoutSettings(workSeconds = 90, restSeconds = 10, rounds = 8))

        assertEquals("Get ready", title)
        assertEquals("Next: work 1:30", text)
        assertEquals(listOf("Pause", "Stop"), actionTitles)
    }

    @Test
    fun `a work announces its round and the next rest`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 8))

        workout.letTimePass(seconds = 5 + 2 * 30)

        assertEquals("Work 3 of 8", title)
        assertEquals("Next: rest 10 s", text)
        assertEquals(listOf("Pause", "Stop"), actionTitles)
    }

    @Test
    fun `a rest announces its round and the next work`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 8))

        workout.letTimePass(seconds = 5 + 20)

        assertEquals("Rest 1 of 8", title)
        assertEquals("Next: work 20 s", text)
        assertEquals(listOf("Pause", "Stop"), actionTitles)
    }

    @Test
    fun `the last work announces the end`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 1))

        workout.letTimePass(seconds = 5)

        assertEquals("Next: done", text)
    }

    @Test
    fun `a pause keeps the phase and offers to resume`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 8))
        workout.letTimePass(seconds = 6)

        workout.send(WorkoutAction.PAUSE)

        assertEquals("Work 1 of 8", title)
        assertEquals("Next: rest 10 s", text)
        assertEquals(listOf("Resume", "Stop"), actionTitles)
        assertEquals("Paused", NotificationCompat.getShortCriticalText(notification))
    }

    @Test
    fun `the notification is ongoing and can be promoted`() {
        workout.start()

        assertTrue(NotificationCompat.getOngoing(notification))
        assertTrue(NotificationCompat.isRequestPromotedOngoing(notification))
        assertTrue(notification.hasPromotableCharacteristics())
    }

    // Android hides the channels of low importance from the lock screen by default.
    @Test
    fun `the channel makes no noise but stays visible on the lock screen`() {
        workout.start()

        val channel =
            RuntimeEnvironment
                .getApplication()
                .getSystemService(NotificationManager::class.java)
                .getNotificationChannel(notification.channelId)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())
    }

    @Test
    fun `a paused notification can still be promoted`() {
        workout.start()

        workout.send(WorkoutAction.PAUSE)

        assertTrue(notification.hasPromotableCharacteristics())
    }

    @Test
    fun `the segments follow the duration and the type of the phases`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2))

        val colorScheme = repitColorScheme(RuntimeEnvironment.getApplication(), isDark = false)
        val expectedSegments =
            listOf(
                20 to colorScheme.workColors.container.toArgb(),
                10 to colorScheme.restColors.container.toArgb(),
                20 to colorScheme.workColors.container.toArgb(),
            )
        assertEquals(expectedSegments, progressStyle.progressSegments.map { it.length to it.color })
    }

    @Test
    @Config(qualifiers = "night")
    fun `the segments follow the dark theme`() {
        workout.start()

        val colorScheme = repitColorScheme(RuntimeEnvironment.getApplication(), isDark = true)
        assertEquals(colorScheme.workColors.container.toArgb(), progressStyle.progressSegments.first().color)
    }

    @Test
    fun `the default workout stays within the ten segments that Android displays`() {
        workout.start(WorkoutSettings())

        assertEquals(8, progressStyle.progressSegments.size)
    }

    @Test
    fun `the progress follows the elapsed time`() {
        workout.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2))

        workout.letTimePass(seconds = 25)

        assertEquals(20, progressStyle.progress)
    }

    @Test
    fun `a running phase has a countdown`() {
        workout.start()

        assertTrue(notification.extras.getBoolean(NotificationCompat.EXTRA_SHOW_CHRONOMETER))
        assertTrue(notification.extras.getBoolean(NotificationCompat.EXTRA_CHRONOMETER_COUNT_DOWN))
    }

    @Test
    fun `the countdown ends with the phase`() {
        engine.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2))

        clock.now += 1_500

        assertEquals(WALL_CLOCK_MILLIS + 3_500, buildNotification().`when`)
    }

    @Test
    fun `a pause has no countdown`() {
        workout.start()

        workout.send(WorkoutAction.PAUSE)

        assertFalse(notification.extras.getBoolean(NotificationCompat.EXTRA_SHOW_CHRONOMETER))
        assertFalse(notification.extras.getBoolean(NotificationCompat.EXTRA_SHOW_WHEN))
    }

    @Test
    fun `resuming moves the end of the countdown`() {
        engine.start(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2))
        clock.now += 1_000
        engine.pause()
        clock.now += 600_000

        engine.resume()

        assertEquals(WALL_CLOCK_MILLIS + 4_000, buildNotification().`when`)
    }

    @Test
    fun `the notification is refreshed every 5 s at most`() {
        workout.start(WorkoutSettings(workSeconds = 60, restSeconds = 10, rounds = 2))
        workout.letTimePass(seconds = 5)

        val notifications =
            List(60) {
                notification.also { workout.letTimePass(seconds = 1) }
            }

        assertEquals(12, notifications.distinctBy { System.identityHashCode(it) }.size)
    }

    @Test
    fun `the notification actions control the workout`() {
        workout.start()

        workout.press(notification.actions.first { it.title == "Pause" })
        assertTrue(WorkoutService.state.value?.isPaused == true)
        workout.press(notification.actions.first { it.title == "Resume" })
        assertTrue(WorkoutService.state.value?.isRunning == true)
        workout.press(notification.actions.first { it.title == "Stop" })
        assertEquals(null, WorkoutService.state.value)
    }

    @Test
    fun `a tap opens the workout`() {
        workout.start()

        val openedActivity = shadowOf(notification.contentIntent).savedIntent.component?.className

        assertEquals(MainActivity::class.java.name, openedActivity)
    }
}
