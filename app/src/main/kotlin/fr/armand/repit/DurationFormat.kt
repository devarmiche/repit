// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.content.res.Resources

private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 60 * 60

/** Formats a duration for a sentence or a label, as "40 s" or "1:30". */
fun Resources.formatDuration(totalSeconds: Int): String =
    if (totalSeconds < SECONDS_PER_MINUTE) {
        getString(R.string.duration_seconds, totalSeconds)
    } else {
        formatClock(totalSeconds)
    }

/** Formats a duration for the large timer, as "40" or "1:30". */
fun Resources.formatClock(totalSeconds: Int): String {
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = totalSeconds / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return when {
        minutes == 0 -> getString(R.string.clock_seconds, seconds)

        // A one-hour phase stays in minutes, as in the settings.
        totalSeconds <= SECONDS_PER_HOUR -> getString(R.string.clock_minutes, minutes, seconds)

        else -> getString(R.string.clock_hours, hours, minutes % SECONDS_PER_MINUTE, seconds)
    }
}
