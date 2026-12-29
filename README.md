# Repit

Repit is an Android interval timer. It alternates work and rest for a chosen number of rounds, and does nothing else.

- Three settings: work, rest, rounds. The last ones are remembered.
- Skip to the previous or next phase during a workout.
- Exact with the screen off, with sounds and vibrations at each phase change.
- Readable from two metres away.
- Live Update in the status bar and on the lock screen from Android 16 QPR1.
- No internet permission, no account, no telemetry.

## Requirements

- Android 8.0 (API 26) or later to run the application.
- JDK 21 and the Android SDK with platform 37.2 to build it. Set `ANDROID_HOME`, or `sdk.dir` in `local.properties`.

## Build

```
./gradlew assembleDebug
./gradlew assembleRelease
```

The release APK is unsigned: the repository contains no signing key. On Windows, use `.\gradlew.bat`.

## Tests

The control command runs on every push and pull request:

```
./gradlew spotlessCheck detekt lint test koverVerify assembleDebug assembleRelease
```

With a device or an emulator connected, run the interface tests:

```
./gradlew connectedDebugAndroidTest
```

To measure the accuracy of a workout, read the timestamps of the debug build with `adb logcat -s Repit`.

## Architecture

One Gradle module, Kotlin and Jetpack Compose. State flows down, actions go up.

- `WorkoutEngine` is pure Kotlin. It computes everything from the deadline of the current phase, so it never drifts.
- `WorkoutService` is a foreground service that owns the engine, wakes it up on time, and publishes its state.
- `WorkoutNotifier` turns a state into a notification, and `AndroidSignalPlayer` generates the sounds.
- `MainActivity` shows `SetupScreen`, or `WorkoutScreen` while a workout exists.
- `SettingsRepository` stores the last settings with DataStore.

## License

Repit is free software under the [GNU General Public License, version 3 or later](LICENSE).
The embedded Roboto Flex font is under the [SIL Open Font License](app/src/main/assets/roboto_flex_ofl.txt).
