# Repit

Native Android interval timer: work, rest, rounds. Package `fr.armand.repit`, single Gradle module.
The full specification is [consignes-timer.md](consignes-timer.md) (in French). Read it before changing behaviour; it wins over this file.

## Commands

PowerShell uses `.\gradlew.bat`, POSIX shells use `./gradlew`.

- Control command, must pass before every commit:
  `./gradlew spotlessCheck detekt lint test koverVerify assembleDebug assembleRelease`
- Format: `./gradlew spotlessApply`
- One test class: `./gradlew testDebugUnitTest --tests "fr.armand.repit.WorkoutEngineTest"`
- Device tests, when a device or emulator is connected: `./gradlew connectedDebugAndroidTest`
- Live Update promotion check: `adb shell dumpsys notification --noredact`

## Priorities

Screen-off reliability, then legibility at two metres, then Live Update, then sobriety.

## Code rules

- Explicit names. Single letters only for `i`, `n`, `x`, `y`, `z` in maths or iteration.
- Fewest files and abstractions possible. No feature that the specification does not list.
- No unrequested defensive error handling, dead code, `TODO`, `!!` or paraphrasing comments.
- No `@Suppress`, lint baseline or disabled detekt rule without a written justification.
- State flows down, actions go up. No business logic in composables or in the service.
- Clock and dispatchers are constructor-injected. No `GlobalScope`, DI framework or navigation library.
- An interface needs two real implementations, test doubles included.
- No internet permission, account or telemetry.

## Engine rules

- Pure Kotlin. The current phase deadline, on `elapsedRealtime`, is the only source of truth.
- Never decrement a counter. The next deadline starts from the previous one.
- After a late wake-up, catch up on expired phases and play only the last signal.

## Language rules

- Everything is in English: code, comments, tests, commits, docs. No translations.
- No hard-coded visible text, including notifications and accessibility labels.
- Full sentences with positional parameters, `plurals` for counts, context comments for ambiguous strings.
- `start`/`end` margins only. Layouts must survive `en-XA`, 200 % font size and landscape.

## Test rules

- Engine changes are test-first. Every bug fix starts with a failing test.
- One behaviour per test, given/when/then, sentence names (camelCase in `androidTest`).
- Hand-written fakes only. No sleeping, real waiting, or dependence on wall clock, time zone or order.
- Never disable, delete or loosen a test to make it pass.
- Engine branch coverage stays at 95 % or more.

## Dependencies and Git

- Repository: https://github.com/devarmiche/repit.git. Every source file starts with `SPDX-License-Identifier: GPL-3.0-or-later`.
- Every dependency must be free software and compatible with the GPLv3.
- Stable, exact versions in `gradle/libs.versions.toml`. Justify each new dependency in the commit message.
- Check recent Android APIs against the official documentation before using them.
- Small Conventional Commits; each one builds and passes tests. Do not push unless asked.
- Report real control-command results and list device checks that were not done.
