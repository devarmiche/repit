// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

class FakeSignalPlayer : SignalPlayer {
    val playedSignals = mutableListOf<Signal>()

    override fun play(signal: Signal) {
        playedSignals += signal
    }
}
