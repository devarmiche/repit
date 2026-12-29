package fr.armand.timer

class FakeSignalPlayer : SignalPlayer {
    val playedSignals = mutableListOf<Signal>()

    override fun play(signal: Signal) {
        playedSignals += signal
    }
}
