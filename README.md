# Repit

A simple interval timer for Android: work, rest, repeat.

<p>
<img src="docs/screenshots/setup.png" width="190" alt="Setup screen: work 40 s, rest 20 s, 8 rounds">
<img src="docs/screenshots/work.png" width="190" alt="Work phase: 38 seconds left, round 1 of 8">
<img src="docs/screenshots/rest.png" width="190" alt="Rest phase: 18 seconds left, round 1 of 8">
<img src="docs/screenshots/work-dark.png" width="190" alt="Work phase in the dark theme, with an orange wallpaper">
</p>

- Big numbers, readable from across the room.
- Beeps and vibrations, even with the screen off.
- Pause, stop or skip a phase. Pause and stop also work from the lock screen.
- Colors from your wallpaper, light or dark.
- No ads, no account, no internet access.

## Install

Download the APK from the [latest release](https://github.com/devarmiche/repit/releases/latest) and open it on your phone. Android 8.0 or later.

## Build

With JDK 21 and the Android SDK: `./gradlew installDebug`. The rules and checks are in [CLAUDE.md](CLAUDE.md), the specification in [consignes-timer.md](consignes-timer.md) (in French).

## License

[GPL-3.0-or-later](LICENSE). The Roboto Flex font is under the [SIL Open Font License](app/src/main/assets/roboto_flex_ofl.txt).
