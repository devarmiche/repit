// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

private const val MAX_PHASE_SECONDS = 60 * 60

enum class Setting(
    val range: IntRange,
    val step: Int,
) {
    WORK(range = 5..MAX_PHASE_SECONDS, step = 5),
    REST(range = 0..MAX_PHASE_SECONDS, step = 5),
    ROUNDS(range = 1..99, step = 1),
}

data class WorkoutSettings(
    val workSeconds: Int = 40,
    val restSeconds: Int = 20,
    val rounds: Int = 8,
) {
    val totalSeconds: Int
        get() = workSeconds * rounds + restSeconds * (rounds - 1)

    operator fun get(setting: Setting): Int =
        when (setting) {
            Setting.WORK -> workSeconds
            Setting.REST -> restSeconds
            Setting.ROUNDS -> rounds
        }

    fun with(
        setting: Setting,
        value: Int,
    ): WorkoutSettings {
        val allowedValue = value.coerceIn(setting.range)
        return when (setting) {
            Setting.WORK -> copy(workSeconds = allowedValue)
            Setting.REST -> copy(restSeconds = allowedValue)
            Setting.ROUNDS -> copy(rounds = allowedValue)
        }
    }
}
