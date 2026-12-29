// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

class FakeClock(
    var now: Long = 1_000_000,
) : Clock {
    override fun elapsedRealtime(): Long = now
}
