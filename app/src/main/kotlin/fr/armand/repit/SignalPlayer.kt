// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

/** A silent gap is a tone without frequency. */
data class Tone(
    val frequencyHertz: Int,
    val durationMillis: Int,
)

enum class Signal(
    vararg val tones: Tone,
) {
    COUNTDOWN(Tone(frequencyHertz = 880, durationMillis = 120)),
    PHASE_CHANGE(Tone(frequencyHertz = 1_320, durationMillis = 600)),
    FINISH(
        Tone(frequencyHertz = 880, durationMillis = 180),
        Tone(frequencyHertz = 0, durationMillis = 60),
        Tone(frequencyHertz = 1_100, durationMillis = 180),
        Tone(frequencyHertz = 0, durationMillis = 60),
        Tone(frequencyHertz = 1_320, durationMillis = 700),
    ),
    ;

    val durationMillis: Int get() = tones.sumOf { it.durationMillis }
}

fun interface SignalPlayer {
    fun play(signal: Signal)
}
