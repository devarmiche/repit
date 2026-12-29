package fr.armand.timer

class FakeClock(
    var now: Long = 1_000_000,
) : Clock {
    override fun elapsedRealtime(): Long = now
}
