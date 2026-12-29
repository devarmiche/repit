// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

private const val MILLIS_PER_SECOND = 1_000L
private const val PREPARATION_SECONDS = 5
private const val COUNTDOWN_BEEPS = 3

enum class PhaseType { PREPARATION, WORK, REST }

data class Phase(
    val type: PhaseType,
    val round: Int,
    val durationMillis: Long,
) {
    // A beep never falls on the start of the phase, where the phase change already sounds.
    val countdownBeeps: Int
        get() = ((durationMillis - 1) / MILLIS_PER_SECOND).coerceAtMost(COUNTDOWN_BEEPS.toLong()).toInt()
}

data class WorkoutState(
    val phases: List<Phase>,
    val phaseDeadline: Long,
    val phaseIndex: Int = 0,
    val countdownBeepsLeft: Int = phases[phaseIndex].countdownBeeps,
    val pausedAt: Long? = null,
    val isFinished: Boolean = false,
) {
    val currentPhase: Phase get() = phases[phaseIndex]
    val previousPhase: Phase? get() = phases.getOrNull(phaseIndex - 1)
    val nextPhase: Phase? get() = phases.getOrNull(phaseIndex + 1)
    val isPaused: Boolean get() = pausedAt != null
    val isRunning: Boolean get() = !isPaused && !isFinished
    val nextEventTime: Long get() = phaseDeadline - countdownBeepsLeft * MILLIS_PER_SECOND

    val rounds: Int get() = phases.last().round

    /** The parts of a progress bar: one per phase or, above [maxPhases], one per round. No preparation. */
    fun segments(maxPhases: Int): List<Phase> {
        val countedPhases = phases.filter { it.type != PhaseType.PREPARATION }
        return if (countedPhases.size <= maxPhases) {
            countedPhases
        } else {
            countedPhases
                .groupBy { it.round }
                .map { (_, round) -> round.first().copy(durationMillis = round.sumOf { it.durationMillis }) }
        }
    }

    /** Time spent in the workout, preparation and pauses excluded. */
    fun elapsedMillis(now: Long): Long = segments(phases.size).sumOf { it.durationMillis } - totalRemainingMillis(now)

    fun phaseRemainingMillis(now: Long): Long = (phaseDeadline - (pausedAt ?: now)).coerceAtLeast(0)

    fun totalRemainingMillis(now: Long): Long {
        val laterPhasesMillis = phases.drop(phaseIndex + 1).sumOf { it.durationMillis }
        return if (currentPhase.type == PhaseType.PREPARATION) {
            laterPhasesMillis
        } else {
            laterPhasesMillis + phaseRemainingMillis(now)
        }
    }
}

fun WorkoutSettings.toPhases(): List<Phase> =
    buildList {
        add(Phase(PhaseType.PREPARATION, round = 1, PREPARATION_SECONDS * MILLIS_PER_SECOND))
        for (round in 1..rounds) {
            add(Phase(PhaseType.WORK, round, workSeconds * MILLIS_PER_SECOND))
            if (restSeconds > 0 && round < rounds) {
                add(Phase(PhaseType.REST, round, restSeconds * MILLIS_PER_SECOND))
            }
        }
    }

fun Long.toDisplayedSeconds(): Int = ((this + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
