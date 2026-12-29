package fr.armand.timer

data class WorkoutSettings(
    val workSeconds: Int = 40,
    val restSeconds: Int = 20,
    val rounds: Int = 8,
) {
    val totalSeconds: Int
        get() = workSeconds * rounds + restSeconds * (rounds - 1)
}
