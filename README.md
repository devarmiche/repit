# Repit

A simple interval timer for your workouts. Choose how long you work, how long you rest and how many rounds you do, then press Start.

| Set up | Work | Rest | Your colors, light or dark |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/setup.png" width="200" alt="Setup screen: work 40 s, rest 20 s, 8 rounds, total 7:40"> | <img src="docs/screenshots/work.png" width="200" alt="Work phase: 38 seconds left, round 1 of 8"> | <img src="docs/screenshots/rest.png" width="200" alt="Rest phase: 18 seconds left, round 1 of 8"> | <img src="docs/screenshots/work-dark.png" width="200" alt="Work phase with an orange wallpaper and the dark theme"> |

## What it does

- **Made to be read from afar.** The time fills the screen, and the whole screen changes color between work and rest.
- **You can put the phone down.** Short beeps count down the last three seconds, and a long beep with a vibration marks each change. The workout continues when the screen is off.
- **Your music keeps playing.** It only gets quieter during a beep.
- **It looks like your phone.** The colors come from your wallpaper on Android 12 and later, and follow the light or dark theme.
- **It respects you.** No ads, no account, no tracking, and no access to the internet.

## How to use it

1. Set **Work**, **Rest** and **Rounds** with the minus and plus buttons. Hold a button to go faster, or tap a value to type it.
2. Press **Start**. You have five seconds to get ready.
3. During the workout, you can pause, stop, or skip to the previous or next phase with the arrows.

Repit remembers your last settings.

You can also follow and control the workout from the notification and the lock screen. On recent versions of Android, the time left appears in the status bar too.

<img src="docs/screenshots/notification.png" width="450" alt="Notification: rest 1 of 8, next work 40 s, with the Pause and Stop buttons">

## Install

Repit needs Android 8.0 or later.

1. On your phone, download the APK file from the [latest release](https://github.com/devarmiche/repit/releases/latest).
2. Open it, and allow your browser to install applications if Android asks.

Updates are not automatic: install the APK of a newer release over the old one, and your settings are kept.

## For developers

You need JDK 21 and the Android SDK with platform 37.2. Set `ANDROID_HOME`, or `sdk.dir` in `local.properties`. On Windows, use `.\gradlew.bat`.

```
./gradlew installDebug
```

This installs the application on the connected phone. Run all the checks before each commit, as the continuous integration does:

```
./gradlew spotlessCheck detekt lint test koverVerify assembleDebug assembleRelease
```

With an emulator connected, `./gradlew connectedDebugAndroidTest` runs the interface tests. The debug build logs the delay of each phase: read it with `adb logcat -s Repit`.

The code is one Kotlin and Jetpack Compose module:

- `WorkoutEngine` computes everything from the deadline of the current phase, so it never drifts.
- `WorkoutService` is the foreground service that runs the engine and publishes its state.
- `WorkoutNotifier` and `AndroidSignalPlayer` produce the notification and the sounds.
- `MainActivity` shows `SetupScreen` or `WorkoutScreen`.

The full specification is in [consignes-timer.md](consignes-timer.md), in French.

## License

Repit is free software under the [GNU General Public License, version 3 or later](LICENSE).
The embedded Roboto Flex font is under the [SIL Open Font License](app/src/main/assets/roboto_flex_ofl.txt).
