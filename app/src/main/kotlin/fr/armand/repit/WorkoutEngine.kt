// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

fun interface Clock {
    fun elapsedRealtime(): Long
}

class WorkoutEngine(
    private val clock: Clock,
    private val signalPlayer: SignalPlayer,
) {
    var state: WorkoutState? = null
        private set

    fun start(settings: WorkoutSettings) {
        if (state?.isFinished == false) return
        val phases = settings.toPhases()
        state = WorkoutState(phases, phaseDeadline = clock.elapsedRealtime() + phases.first().durationMillis)
    }

    fun advance() = advanceTo(clock.elapsedRealtime())

    fun pause() {
        val now = clock.elapsedRealtime()
        advanceTo(now)
        state = state?.let { if (it.isRunning) it.copy(pausedAt = now) else it }
    }

    fun resume() {
        val now = clock.elapsedRealtime()
        state =
            state?.let { paused ->
                paused.pausedAt?.let { paused.copy(phaseDeadline = paused.phaseDeadline + now - it, pausedAt = null) }
                    ?: paused
            }
    }

    /**
     * Opens the phase [offset] places away, backwards if negative, with its whole duration.
     * It counts from the last known phase, which is the one the user sees, even if its deadline has just expired.
     */
    fun skipPhases(offset: Int) {
        val now = clock.elapsedRealtime()
        val currentState = state?.takeIf { !it.isFinished } ?: return
        val targetIndex = currentState.phaseIndex + offset
        val targetPhase = currentState.phases.getOrNull(targetIndex) ?: return
        state =
            currentState.copy(
                phaseDeadline = now + targetPhase.durationMillis,
                phaseIndex = targetIndex,
                countdownBeepsLeft = targetPhase.countdownBeeps,
                pausedAt = currentState.pausedAt?.let { now },
            )
        if (currentState.isRunning) signalPlayer.play(Signal.PHASE_CHANGE)
    }

    fun stop() {
        state = state?.takeIf { it.isFinished }
    }

    private fun advanceTo(now: Long) {
        var advancedState = state ?: return
        var lastSignal: Signal? = null
        while (advancedState.isRunning && now >= advancedState.nextEventTime) {
            lastSignal = advancedState.nextSignal()
            advancedState = advancedState.afterNextEvent()
        }
        state = advancedState
        lastSignal?.let(signalPlayer::play)
    }

    private fun WorkoutState.nextSignal(): Signal =
        when {
            countdownBeepsLeft > 0 -> Signal.COUNTDOWN
            nextPhase != null -> Signal.PHASE_CHANGE
            else -> Signal.FINISH
        }

    private fun WorkoutState.afterNextEvent(): WorkoutState {
        val followingPhase = nextPhase
        return when {
            countdownBeepsLeft > 0 -> {
                copy(countdownBeepsLeft = countdownBeepsLeft - 1)
            }

            followingPhase == null -> {
                copy(isFinished = true)
            }

            else -> {
                copy(
                    phaseDeadline = phaseDeadline + followingPhase.durationMillis,
                    phaseIndex = phaseIndex + 1,
                    countdownBeepsLeft = followingPhase.countdownBeeps,
                )
            }
        }
    }
}
