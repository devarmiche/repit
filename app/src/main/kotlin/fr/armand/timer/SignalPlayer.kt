package fr.armand.timer

enum class Signal { COUNTDOWN, PHASE_CHANGE, FINISH }

fun interface SignalPlayer {
    fun play(signal: Signal)
}
