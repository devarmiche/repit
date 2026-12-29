// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

enum class Signal { COUNTDOWN, PHASE_CHANGE, FINISH }

fun interface SignalPlayer {
    fun play(signal: Signal)
}
