This is Nudge, an Android-only (API 35+) alarm app written natively in Kotlin with Jetpack Compose and Material 3. There is no React Native, Expo, JavaScript or TypeScript. Offline by default: no analytics, telemetry or background network use. The only network use is the user-initiated "Check for updates" (GitHub releases API and release downloads, `ui/Updates.kt`, `Updater.kt`), which is why the app declares `INTERNET`; never add other network calls.

Layout (all under `android/app/src/main/java/com/irahuldutta02/nudge/`):
- Root package: the alarm engine (`AlarmDb`, `AlarmStore`, `AlarmScheduler`, `NextTrigger`, `Receivers`, `RingService`, `RingActivity`, `Backup`, `Updater`) and `Clocks` (timer, stopwatch, Pomodoro: saved start/end times, no running service). It must keep working with the UI process gone. `RingActivity` is plain Android views on purpose; it reads theme colors from the `nudge_prefs` SharedPreferences, which `ui/App.kt` writes.
- `logic/`: pure Kotlin (no Android UI), covered by unit tests in `android/app/src/test/`.
- `ui/`: Compose screens and components. Use Material 3 components (`Card(onClick)`, `Surface(onClick)`, `Switch`, chips) so ripples are clipped to their shape; do not use `clickable` on an unclipped box.
- `scripts/`: `build.sh` (signed release APK and AAB into `release/`), `release.sh`, `setup-signing.sh`.
- Version lives in `android/version.properties`.

## Commands

Run from `android/` (JDK 17, `ANDROID_HOME` set; `scripts/build.sh` finds both):

```bash
./gradlew :app:compileDebugKotlin    # fast compile check
./gradlew :app:testDebugUnitTest     # unit tests
./gradlew :app:lintDebug             # lint
../scripts/build.sh                  # signed release build
```

Run the unit tests and a compile before declaring any task done. Keep Compose BOM and `compileSdk` in step: a library that needs a newer `compileSdk` than is installed fails `checkReleaseAarMetadata`.

## Rules

- When changing an alarm field, update `Alarm.kt`, `AlarmDb.kt` (with a migration), `Backup.kt`, `logic/BackupValidation.kt`, the editor (`ui/AlarmOptions.kt`) and the tests.
- Never commit keystores, `keystore.properties` or `local.properties`.
