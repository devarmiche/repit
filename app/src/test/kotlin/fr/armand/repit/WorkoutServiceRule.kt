// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.app.Notification
import android.os.Looper
import org.junit.rules.ExternalResource
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowService
import java.time.Duration

/** Delivers intents to a real service and moves the simulated clock. */
class WorkoutServiceRule : ExternalResource() {
    private val application by lazy { RuntimeEnvironment.getApplication() }
    private val controller by lazy { Robolectric.buildService(WorkoutService::class.java).create() }
    private var startId = 0

    val shadowService: ShadowService get() = shadowOf(controller.get())

    override fun after() {
        destroy()
        WorkoutService.dismissFinishedWorkout()
    }

    fun destroy() {
        controller.get().onDestroy()
    }

    fun start(settings: WorkoutSettings = WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 2)) {
        WorkoutService.start(application, settings)
        deliverStartedIntent()
    }

    fun send(action: WorkoutAction) {
        WorkoutService.send(application, action)
        deliverStartedIntent()
    }

    fun press(action: Notification.Action) {
        action.actionIntent.send()
        shadowOf(Looper.getMainLooper()).idle()
        deliverStartedIntent()
    }

    fun letTimePass(
        seconds: Long = 0,
        milliseconds: Long = 0,
    ) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds).plusMillis(milliseconds))

    private fun deliverStartedIntent() {
        controller.get().onStartCommand(shadowOf(application).nextStartedService, 0, ++startId)
        shadowOf(Looper.getMainLooper()).idle()
    }
}
