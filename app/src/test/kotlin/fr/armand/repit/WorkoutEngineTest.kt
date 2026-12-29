// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PREPARATION_MILLIS = 5_000L

class WorkoutEngineTest {
    private val clock = FakeClock()
    private val signalPlayer = FakeSignalPlayer()
    private val engine = WorkoutEngine(clock, signalPlayer)
    private val startTime = clock.now

    private val state: WorkoutState
        get() = checkNotNull(engine.state)

    private fun start(
        workSeconds: Int = 20,
        restSeconds: Int = 10,
        rounds: Int = 8,
    ) = engine.start(WorkoutSettings(workSeconds, restSeconds, rounds))

    private fun wakeUpAt(millisSinceStart: Long) {
        clock.now = startTime + millisSinceStart
        engine.advance()
    }

    private fun wakeUpOnTimeUntilTheEnd(onWakeUp: () -> Unit = {}) {
        while (state.isRunning) {
            clock.now = state.nextEventTime
            engine.advance()
            onWakeUp()
        }
    }

    @Test
    fun `starting a workout opens a 5 s preparation`() {
        start()

        assertEquals(Phase(PhaseType.PREPARATION, round = 1, durationMillis = 5_000), state.currentPhase)
        assertEquals(5_000, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `eight rounds of 20 s and 10 s end 3 min 50 s after the preparation`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 8)

        wakeUpOnTimeUntilTheEnd()

        assertEquals(PREPARATION_MILLIS + 230_000, clock.now - startTime)
    }

    @Test
    fun `two rounds play the exact sequence of phases and signals`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 2)
        val events = mutableListOf<Triple<Long, PhaseType, Signal>>()

        wakeUpOnTimeUntilTheEnd {
            events +=
                Triple((clock.now - startTime) / 1_000, state.currentPhase.type, signalPlayer.playedSignals.last())
        }

        assertEquals(
            listOf(
                Triple(2L, PhaseType.PREPARATION, Signal.COUNTDOWN),
                Triple(3L, PhaseType.PREPARATION, Signal.COUNTDOWN),
                Triple(4L, PhaseType.PREPARATION, Signal.COUNTDOWN),
                Triple(5L, PhaseType.WORK, Signal.PHASE_CHANGE),
                Triple(22L, PhaseType.WORK, Signal.COUNTDOWN),
                Triple(23L, PhaseType.WORK, Signal.COUNTDOWN),
                Triple(24L, PhaseType.WORK, Signal.COUNTDOWN),
                Triple(25L, PhaseType.REST, Signal.PHASE_CHANGE),
                Triple(32L, PhaseType.REST, Signal.COUNTDOWN),
                Triple(33L, PhaseType.REST, Signal.COUNTDOWN),
                Triple(34L, PhaseType.REST, Signal.COUNTDOWN),
                Triple(35L, PhaseType.WORK, Signal.PHASE_CHANGE),
                Triple(52L, PhaseType.WORK, Signal.COUNTDOWN),
                Triple(53L, PhaseType.WORK, Signal.COUNTDOWN),
                Triple(54L, PhaseType.WORK, Signal.COUNTDOWN),
                Triple(55L, PhaseType.WORK, Signal.FINISH),
            ),
            events,
        )
        assertEquals(events.size, signalPlayer.playedSignals.size)
    }

    @Test
    fun `without rest the works follow each other`() {
        start(workSeconds = 20, restSeconds = 0, rounds = 3)

        assertEquals(
            listOf(PhaseType.PREPARATION, PhaseType.WORK, PhaseType.WORK, PhaseType.WORK),
            state.phases.map { it.type },
        )
    }

    @Test
    fun `a single round has no rest`() {
        start(rounds = 1)

        assertEquals(listOf(PhaseType.PREPARATION, PhaseType.WORK), state.phases.map { it.type })
    }

    @Test
    fun `a phase shorter than the countdown only beeps inside the phase`() {
        start(workSeconds = 5, restSeconds = 2, rounds = 2)
        wakeUpAt(10_000)
        signalPlayer.playedSignals.clear()

        wakeUpAt(11_000)
        wakeUpAt(12_000)

        assertEquals(listOf(Signal.COUNTDOWN, Signal.PHASE_CHANGE), signalPlayer.playedSignals)
    }

    @Test
    fun `the shortest work on 99 rounds ends on time`() {
        start(workSeconds = 5, restSeconds = 0, rounds = 99)

        wakeUpOnTimeUntilTheEnd()

        assertEquals(PREPARATION_MILLIS + 99 * 5_000, clock.now - startTime)
    }

    @Test
    fun `the longest workout ends on time`() {
        start(workSeconds = 3_600, restSeconds = 3_600, rounds = 99)

        wakeUpOnTimeUntilTheEnd()

        assertEquals(PREPARATION_MILLIS + (99 + 98) * 3_600_000L, clock.now - startTime)
    }

    @Test
    fun `an exact second is displayed as is`() {
        assertEquals(12, 12_000L.toDisplayedSeconds())
    }

    @Test
    fun `one millisecond above a second is rounded up`() {
        assertEquals(13, 12_001L.toDisplayedSeconds())
    }

    @Test
    fun `one millisecond below a second is rounded up`() {
        assertEquals(12, 11_999L.toDisplayedSeconds())
    }

    @Test
    fun `resuming after a long pause keeps the remaining time`() {
        start()
        wakeUpAt(12_345)
        engine.pause()

        clock.now += 3_600_000
        engine.resume()

        assertEquals(12_655, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `the remaining time does not move during a pause`() {
        start()
        wakeUpAt(12_345)
        engine.pause()

        clock.now += 3_600_000

        assertEquals(12_655, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `repeated pauses delay the end by their exact duration`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 2)
        repeat(5) {
            clock.now += 1_111
            engine.pause()
            clock.now += 7_777
            engine.resume()
        }

        wakeUpOnTimeUntilTheEnd()

        assertEquals(PREPARATION_MILLIS + 50_000 + 5 * 7_777, clock.now - startTime)
    }

    @Test
    fun `pausing during the preparation keeps the preparation`() {
        start()
        wakeUpAt(1_500)
        engine.pause()

        clock.now += 60_000
        engine.advance()
        engine.resume()

        assertEquals(PhaseType.PREPARATION, state.currentPhase.type)
        assertEquals(3_500, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `resuming does not repeat a countdown beep that was already played`() {
        start()
        wakeUpAt(2_000)
        engine.pause()
        engine.resume()

        engine.advance()

        assertEquals(listOf(Signal.COUNTDOWN), signalPlayer.playedSignals)
    }

    @Test
    fun `pausing after an expired deadline pauses the following phase`() {
        start()
        clock.now = startTime + 6_000

        engine.pause()

        assertEquals(PhaseType.WORK, state.currentPhase.type)
        assertEquals(19_000, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `pausing after the planned end finishes the workout`() {
        start(rounds = 1)
        clock.now = startTime + 60_000

        engine.pause()

        assertTrue(state.isFinished)
        assertFalse(state.isPaused)
    }

    @Test
    fun `irregular wake-ups on 99 rounds do not drift`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 99)
        val phaseEnds = mutableSetOf<Long>()
        var wakeUpCount = 0L

        while (state.isRunning) {
            phaseEnds += state.phaseDeadline - startTime
            clock.now = state.nextEventTime + wakeUpCount++ * 37 % 450
            engine.advance()
        }

        val expectedPhaseEnds =
            listOf(5_000L) + (0 until 99).flatMap { listOf(25_000L + it * 30_000, 35_000L + it * 30_000) }.dropLast(1)
        assertEquals(expectedPhaseEnds, phaseEnds.toList())
    }

    @Test
    fun `a late wake-up that skips phases lands in the right phase`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 8)

        wakeUpAt(70_000)

        assertEquals(Phase(PhaseType.WORK, round = 3, durationMillis = 20_000), state.currentPhase)
        assertEquals(15_000, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `a late wake-up that skips phases plays a single signal`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 8)

        wakeUpAt(70_000)

        assertEquals(listOf(Signal.PHASE_CHANGE), signalPlayer.playedSignals)
    }

    @Test
    fun `a wake-up after the planned end finishes the workout`() {
        start(rounds = 2)

        wakeUpAt(3_600_000)

        assertTrue(state.isFinished)
        assertEquals(0, state.totalRemainingMillis(clock.now))
        assertEquals(listOf(Signal.FINISH), signalPlayer.playedSignals)
    }

    @Test
    fun `an early wake-up changes nothing`() {
        start()
        val stateBefore = state

        wakeUpAt(1_999)

        assertEquals(stateBefore, state)
        assertEquals(emptyList<Signal>(), signalPlayer.playedSignals)
    }

    @Test
    fun `the total remaining time excludes the preparation`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 8)

        assertEquals(230_000, state.totalRemainingMillis(clock.now))
    }

    @Test
    fun `the total remaining time decreases during a phase`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 8)

        wakeUpAt(6_000)

        assertEquals(229_000, state.totalRemainingMillis(clock.now))
    }

    @Test
    fun `starting during a workout has no effect`() {
        start(rounds = 8)
        val stateBefore = state

        clock.now += 1_000
        start(rounds = 3)

        assertEquals(stateBefore, state)
    }

    @Test
    fun `starting after the end opens a new workout`() {
        start(rounds = 1)
        wakeUpAt(60_000)

        start(rounds = 3)

        assertEquals(PhaseType.PREPARATION, state.currentPhase.type)
        assertFalse(state.isFinished)
    }

    @Test
    fun `pausing during a pause has no effect`() {
        start()
        engine.pause()
        val stateBefore = state

        clock.now += 1_000
        engine.pause()

        assertEquals(stateBefore, state)
    }

    @Test
    fun `resuming a running workout has no effect`() {
        start()
        val stateBefore = state

        clock.now += 1_000
        engine.resume()

        assertEquals(stateBefore, state)
    }

    @Test
    fun `skipping forward opens the next phase with its whole duration`() {
        start(workSeconds = 20, restSeconds = 10)
        wakeUpAt(PREPARATION_MILLIS + 7_000)

        engine.skipPhases(1)

        assertEquals(Phase(PhaseType.REST, round = 1, durationMillis = 10_000), state.currentPhase)
        assertEquals(10_000, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `skipping back opens the previous phase with its whole duration`() {
        start(workSeconds = 20, restSeconds = 10)
        wakeUpAt(PREPARATION_MILLIS + 27_000)

        engine.skipPhases(-1)

        assertEquals(Phase(PhaseType.WORK, round = 1, durationMillis = 20_000), state.currentPhase)
        assertEquals(20_000, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `the phases after a skip follow each other from the time of the skip`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 2)
        wakeUpAt(PREPARATION_MILLIS + 7_000)
        engine.skipPhases(1)
        val skipTime = clock.now

        wakeUpOnTimeUntilTheEnd()

        assertEquals(30_000, clock.now - skipTime)
    }

    @Test
    fun `skipping plays the phase change signal once`() {
        start()

        engine.skipPhases(1)

        assertEquals(listOf(Signal.PHASE_CHANGE), signalPlayer.playedSignals)
    }

    @Test
    fun `a skipped phase plays its whole countdown`() {
        start(workSeconds = 20, restSeconds = 10)
        wakeUpAt(PREPARATION_MILLIS + 18_500)
        engine.skipPhases(1)
        signalPlayer.playedSignals.clear()

        repeat(3) {
            clock.now = state.nextEventTime
            engine.advance()
        }

        assertEquals(List(3) { Signal.COUNTDOWN }, signalPlayer.playedSignals)
    }

    @Test
    fun `skipping right after an unnoticed deadline starts from the displayed phase`() {
        start()
        clock.now += PREPARATION_MILLIS + 10

        engine.skipPhases(1)

        assertEquals(PhaseType.WORK, state.currentPhase.type)
    }

    @Test
    fun `skipping during a pause stays paused and silent`() {
        start()
        engine.pause()
        clock.now += 60_000

        engine.skipPhases(1)

        assertTrue(state.isPaused)
        assertEquals(emptyList<Signal>(), signalPlayer.playedSignals)
    }

    @Test
    fun `resuming after a skip during a pause plays the whole phase`() {
        start(workSeconds = 20)
        engine.pause()
        clock.now += 60_000
        engine.skipPhases(1)
        clock.now += 60_000

        engine.resume()

        assertEquals(PhaseType.WORK, state.currentPhase.type)
        assertEquals(20_000, state.phaseRemainingMillis(clock.now))
    }

    @Test
    fun `skipping back from the preparation has no effect`() {
        start()
        val stateBefore = state

        engine.skipPhases(-1)

        assertEquals(stateBefore, state)
    }

    @Test
    fun `skipping forward from the last phase has no effect`() {
        start(rounds = 1)
        wakeUpAt(PREPARATION_MILLIS)
        val stateBefore = state

        engine.skipPhases(1)

        assertEquals(stateBefore, state)
    }

    @Test
    fun `skipping after the end has no effect`() {
        start(rounds = 2)
        wakeUpAt(600_000)
        val stateBefore = state

        engine.skipPhases(-1)

        assertEquals(stateBefore, state)
    }

    @Test
    fun `stopping ends the workout`() {
        start()

        engine.stop()

        assertNull(engine.state)
    }

    @Test
    fun `stopping during a pause ends the workout`() {
        start()
        engine.pause()

        engine.stop()

        assertNull(engine.state)
    }

    @Test
    fun `stopping after the end has no effect`() {
        start(rounds = 1)
        wakeUpAt(60_000)

        engine.stop()

        assertNotNull(engine.state)
    }

    @Test
    fun `actions without a workout have no effect`() {
        engine.pause()
        engine.resume()
        engine.skipPhases(-1)
        engine.skipPhases(1)
        engine.stop()
        engine.advance()

        assertNull(engine.state)
        assertEquals(emptyList<Signal>(), signalPlayer.playedSignals)
    }

    @Test
    fun `a bar has one segment per phase without the preparation`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 8)

        assertEquals(state.phases.drop(1), state.segments(maxPhases = 15))
    }

    @Test
    fun `a bar with too many phases has one segment per round`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 9)

        val expectedSegments =
            (1..8).map { Phase(PhaseType.WORK, it, durationMillis = 30_000) } +
                Phase(PhaseType.WORK, round = 9, durationMillis = 20_000)
        assertEquals(expectedSegments, state.segments(maxPhases = 15))
    }

    @Test
    fun `the elapsed time excludes the preparation and pauses`() {
        start(workSeconds = 20, restSeconds = 10, rounds = 2)
        wakeUpAt(27_000)
        engine.pause()

        clock.now += 60_000

        assertEquals(22_000, state.elapsedMillis(clock.now))
    }
}
