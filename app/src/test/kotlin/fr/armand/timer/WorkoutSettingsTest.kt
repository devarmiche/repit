package fr.armand.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutSettingsTest {
    @Test
    fun `eight rounds of 20 s and 10 s last exactly 3 min 50 s`() {
        val settings = WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 8)

        assertEquals(3 * 60 + 50, settings.totalSeconds)
    }

    @Test
    fun `a single round lasts only its work`() {
        val settings = WorkoutSettings(workSeconds = 30, restSeconds = 10, rounds = 1)

        assertEquals(30, settings.totalSeconds)
    }

    @Test
    fun `the first launch proposes 40 s of work, 20 s of rest and 8 rounds`() {
        val settings = WorkoutSettings()

        assertEquals(WorkoutSettings(workSeconds = 40, restSeconds = 20, rounds = 8), settings)
    }
}
