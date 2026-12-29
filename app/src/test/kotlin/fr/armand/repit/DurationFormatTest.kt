// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class DurationFormatTest {
    private val resources get() = RuntimeEnvironment.getApplication().resources

    @Test
    fun `a duration below one minute shows its unit`() {
        assertEquals("40 s", resources.formatDuration(40))
    }

    @Test
    fun `a duration from one minute shows minutes and seconds`() {
        assertEquals("1:05", resources.formatDuration(65))
    }

    @Test
    fun `one hour stays in minutes`() {
        assertEquals("60:00", resources.formatDuration(3_600))
    }

    @Test
    fun `a duration above one hour shows hours`() {
        assertEquals("1:01:05", resources.formatDuration(3_665))
    }

    @Test
    fun `the large timer has no unit`() {
        assertEquals("40", resources.formatClock(40))
    }

    @Test
    @Config(qualifiers = "ar-rEG")
    fun `digits follow the system language`() {
        assertEquals("٤٠", resources.formatClock(40))
    }
}
