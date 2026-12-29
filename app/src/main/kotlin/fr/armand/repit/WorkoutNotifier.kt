// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration.UI_MODE_NIGHT_MASK
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.ProgressStyle
import androidx.core.app.NotificationManagerCompat

private const val CHANNEL_ID = "workout"
private const val MILLIS_PER_SECOND = 1_000

// Above ten segments, Android 17 merges them all into a single plain bar.
private const val MAX_PHASE_SEGMENTS = 10

/** Builds a notification that Android can promote to a Live Update. */
class WorkoutNotifier(
    private val context: Context,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) {
    init {
        // By default, Android hides the channels of low importance from the lock screen.
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.notification_channel))
                .setSound(null, null)
                .setVibrationEnabled(false)
                .build(),
        )
    }

    fun build(
        state: WorkoutState,
        now: Long,
    ): Notification {
        val openWorkout =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val builder =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.resources.workoutTitle(state))
                .setContentIntent(openWorkout)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setRequestPromotedOngoing(true)
                .setShowWhen(state.isRunning)
                .setStyle(progressStyle(state, now))
        if (state.isRunning) {
            builder
                .setWhen(currentTimeMillis() + state.phaseRemainingMillis(now))
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
        if (state.isPaused) builder.setShortCriticalText(context.getString(R.string.paused))
        if (!state.isFinished) {
            builder.setContentText(context.resources.nextPhaseText(state))
            if (state.isPaused) {
                builder.addAction(R.string.resume, WorkoutAction.RESUME)
            } else {
                builder.addAction(R.string.pause, WorkoutAction.PAUSE)
            }
            builder.addAction(R.string.stop, WorkoutAction.STOP)
        }
        return builder.build()
    }

    private fun progressStyle(
        state: WorkoutState,
        now: Long,
    ): ProgressStyle {
        val isDark = context.resources.configuration.uiMode and UI_MODE_NIGHT_MASK == UI_MODE_NIGHT_YES
        val colorScheme = repitColorScheme(context, isDark)
        return ProgressStyle()
            .setProgressSegments(state.segments(MAX_PHASE_SEGMENTS).map { it.toProgressSegment(colorScheme) })
            .setProgress((state.elapsedMillis(now) / MILLIS_PER_SECOND).toInt())
    }

    private fun Phase.toProgressSegment(colorScheme: ColorScheme): ProgressStyle.Segment =
        ProgressStyle.Segment((durationMillis / MILLIS_PER_SECOND).toInt()).setColor(
            (if (type == PhaseType.REST) colorScheme.restColors else colorScheme.workColors).container.toArgb(),
        )

    private fun NotificationCompat.Builder.addAction(
        @StringRes label: Int,
        action: WorkoutAction,
    ) {
        val intent =
            PendingIntent.getService(context, 0, WorkoutService.intent(context, action), PendingIntent.FLAG_IMMUTABLE)
        addAction(0, context.getString(label), intent)
    }

    companion object {
        const val NOTIFICATION_ID = 1
    }
}
