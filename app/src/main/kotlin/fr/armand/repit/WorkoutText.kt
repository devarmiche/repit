// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.content.res.Resources

/** Names the phase and the round in one sentence, for the notification and TalkBack. */
fun Resources.workoutTitle(state: WorkoutState): String =
    when {
        state.isFinished -> {
            getString(R.string.done)
        }

        else -> {
            when (state.currentPhase.type) {
                PhaseType.PREPARATION -> getString(R.string.get_ready)
                PhaseType.WORK -> getString(R.string.work_title, state.currentPhase.round, state.rounds)
                PhaseType.REST -> getString(R.string.rest_title, state.currentPhase.round, state.rounds)
            }
        }
    }

fun Resources.nextPhaseText(state: WorkoutState): String {
    val nextPhase = state.nextPhase ?: return getString(R.string.next_done)
    val duration = formatDuration(nextPhase.durationMillis.toDisplayedSeconds())
    return getString(if (nextPhase.type == PhaseType.REST) R.string.next_rest else R.string.next_work, duration)
}
