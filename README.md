<div align="center">

<img src="assets/readme/icon.png" width="160" height="160" alt="Nudge app icon">

<h1>Nudge</h1>

<p>Alarms, timer, stopwatch and Pomodoro. It rings when it should, and gets out of the way when it shouldn't.</p>

[![Latest release](https://img.shields.io/github/v/release/irahuldutta02/nudge?style=flat-square&label=release)](https://github.com/irahuldutta02/nudge/releases/latest)
![Android 15 or later](https://img.shields.io/badge/Android-15%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![Built with Kotlin and Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)

**[Download for Android](https://github.com/irahuldutta02/nudge/releases/latest)**

</div>

Nudge is an Android clock app: alarms with repeats that fit real life, groups that ring several alarms in a row, and a timer, stopwatch and Pomodoro. Alarms and timers ring with the app closed, with the phone asleep and after a restart. It works offline, and it only goes online when you ask it to check for an update. No account, no analytics.

## Install

1. Download the `.apk` from the [latest release](https://github.com/irahuldutta02/nudge/releases/latest).
2. Open it. If Android asks, allow installs from your browser or file manager.
3. Open Nudge and follow the short setup. It asks for the four permissions alarms need, one at a time.

> [!NOTE]
> Nudge is installed from a file rather than the Play Store, so Android shows an "unknown app" prompt the first time. Updates must be signed with the same key as the version you have installed.

Nudge needs Android 15 (API 35) or later.

## Features

### Alarms

| Feature                | What it does                                                                                                                                                                                     |
| :--------------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Reliable ringing**   | Alarms use `AlarmManager.setAlarmClock`, so they fire in Doze and after the app is swiped away. A boot, clock and time zone receiver re-registers them.                                          |
| **Next alarm first**   | The next alarm stays pinned at the top with a live countdown. The rest are listed under Today, Tomorrow, Later and Off.                                                                          |
| **Flexible repeats**   | Once, daily, weekly, monthly, yearly or custom dates. Repeat every N days, weeks, months or years, with an optional end date. A 31st-of-the-month alarm rings on the last day of shorter months. |
| **Skip next**          | Skip one occurrence of a repeating alarm without editing it, and undo it.                                                                                                                        |
| **Ring styles**        | Full screen over the lock screen, a heads-up notification, or silent. Sound, vibration and snooze are set per alarm.                                                                             |
| **Dismiss challenges** | Stop an alarm with a button, a swipe, a math problem or a typed sentence, chosen per alarm.                                                                                                      |
| **Hard to miss**       | An alarm can ring during Do Not Disturb, and at full volume whatever the phone is set to.                                                                                                        |
| **Try it first**       | Preview an alarm from its editor, or ring a test alarm in 10 seconds from Settings.                                                                                                              |

### Groups

| Feature                   | What it does                                                                    |
| :------------------------ | :------------------------------------------------------------------------------ |
| **Create group alarms**   | Create N alarms at a set interval, such as a wake-up sequence every 10 minutes. |
| **Group existing alarms** | Put alarms that are not in a group yet into a new one.                          |
| **Control together**      | Switch a whole group on or off, or skip today for every alarm in it, with undo. |

### Timer, stopwatch and Pomodoro

| Feature            | What it does                                                                                                                                              |
| :----------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Timer**          | Spin the wheels or tap a preset, from 1 minute to 1 hour. Pause it, or add a minute while it runs or when it rings. One timer at a time.                  |
| **Stopwatch**      | Counts in hundredths of a second, with laps that mark the fastest and slowest. Reset can be undone.                                                       |
| **Pomodoro**       | Focus and break lengths you choose, a long break after a few sessions, and today's focus total. It waits for you between phases or keeps going by itself. |
| **Always running** | All three keep going with the app closed and after a restart, with controls in the notification. A timer never cuts off an alarm that is ringing.         |

### Everywhere

- **Updates inside the app.** Check for a newer release in Settings, see what changed, and install it without leaving Nudge.
- **Backup and restore** to a versioned JSON file through the system file picker, or by sharing the JSON file to Nudge. Replace everything or merge into what you have. Backups hold alarms and groups, not the timer, stopwatch or Pomodoro.
- **Themes**: Material You (follows your wallpaper) or Amber, Ocean, Forest, Rose, Violet and Sunset, each in light or dark, or following the system.
- **Phone-maker tips** in Settings for Xiaomi and other phones that stop background apps.

## Permissions

Alarms and timers cannot work reliably without these, so Nudge asks for all four at first launch and tells you plainly if one is turned off later.

| Permission           | Used for                                                                                                 |
| :------------------- | :------------------------------------------------------------------------------------------------------- |
| Notifications        | Ringing alarms and timers, missed-alarm notices, and controls for a running timer, stopwatch or Pomodoro |
| Alarms & reminders   | Ringing at the exact time you chose                                                                      |
| Full-screen alerts   | Lighting up the screen and ringing over the lock screen                                                  |
| Unrestricted battery | Keeping alarms alive after the app is closed or the phone idles                                          |

Two more permissions are used only for updates: **Internet**, to reach GitHub when you tap Check for updates, and **Install unknown apps**, which Android asks you to allow the first time you install an update.

## Privacy

Your alarms, timers and focus history stay on your phone. Nudge has no account, ads or analytics, and sends none of your data anywhere. Backups are files you create and move yourself.

The only time Nudge goes online is when you tap **Check for updates** in Settings. It then asks GitHub for the latest release, and if you choose to install it, downloads the file, checks its SHA-256 against the one published with the release, and hands it to Android's installer. Android only accepts the update if it is signed with the same key as the version you have.

## Build from source

You need JDK 17 and the Android SDK (platform 37 and build tools). Nudge is a native Android app: Kotlin, Jetpack Compose and Material 3, with no React Native or Expo.

```sh
git clone https://github.com/irahuldutta02/nudge.git
cd nudge
./scripts/setup-signing.sh   # once: creates a local keystore
./scripts/build.sh
```

The signed `nudge-preview.apk` and `.aab` are written to `release/`. Keep the keystore backed up: Android only updates an app signed with the same key. Set `AAB=0` to skip the bundle.

To publish a release, run `./scripts/release.sh patch` (or `minor`, `major`, `X.Y.Z`). It bumps `android/version.properties`, builds, writes a `.sha256` for each file, and asks before it commits, tags, pushes or uploads anything. Add `--dry-run` to only print the plan.

### Develop

Open `android/` in Android Studio, or use Gradle from that folder:

```sh
cd android
./gradlew :app:installDebug      # build and install on a device or emulator
./gradlew :app:testDebugUnitTest # unit tests
./gradlew :app:lintDebug         # lint
```

The code is in `android/app/src/main/java/com/irahuldutta02/nudge/`. `ui/` is Compose (screens, components, theme), `logic/` is plain Kotlin with the unit tests (repeat rules, groups, timer, stopwatch and Pomodoro, backup checks, update parsing, themes), and the root package is the alarm engine: SQLite database, `AlarmManager` scheduler, receivers, foreground ring service, the ring screen, and `Clocks`, which runs the timer, stopwatch and Pomodoro from saved start and end times instead of a background service. Everything keeps working with the app closed, because the engine does not depend on the UI.

## Author

Built by **Rahul Dutta** · [rahultech.in](https://rahultech.in) · [LinkedIn](https://www.linkedin.com/in/irahuldutta02)
