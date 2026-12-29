// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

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

    @Test
    fun `work stays between 5 s and 60 min`() {
        assertSettingStaysWithin(Setting.WORK, minimum = 5, maximum = 3_600)
    }

    @Test
    fun `rest stays between 0 and 60 min`() {
        assertSettingStaysWithin(Setting.REST, minimum = 0, maximum = 3_600)
    }

    @Test
    fun `rounds stay between 1 and 99`() {
        assertSettingStaysWithin(Setting.ROUNDS, minimum = 1, maximum = 99)
    }

    private fun assertSettingStaysWithin(
        setting: Setting,
        minimum: Int,
        maximum: Int,
    ) {
        val settings = WorkoutSettings()

        val restrictedValues =
            listOf(
                minimum - 1,
                minimum,
                maximum,
                maximum + 1,
            ).map { settings.with(setting, it)[setting] }

        assertEquals(listOf(minimum, minimum, maximum, maximum), restrictedValues)
    }
}
