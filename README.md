# Sex Gong

A joke app for you and your partner (and later, friends). One tap, or a widget on the home screen, sends a gong — a humorous "session complete" notification — to someone in a small circle.

It is a comedy notifier, not an adult-content app, and it is not meant for anyone under 18.

## Current status

The source for the v0.1 local demo is in this folder. Version 0.1.0-demo (version code 1).

This demo runs only on the phone. It stores data in a Room database on the device. Firebase and the Play Store were never started. There is no live website or Play Store page. The original demo APK is not in this repo.

A build will not finish as-is. Two pieces are still missing:

- The gong sound file, which should live at `app/src/main/res/raw/classic_gong.wav`
- The usual Gradle wrapper (`gradlew` and `gradle/wrapper`)

## Who it's for

You and your partner first. Later, any friends you invite. The demo can run two profiles on one phone so it can "gong" itself.

## Package and stack

- Package name: `com.shaun.sexgong` (debug builds use `com.shaun.sexgong.debug`)
- Version: 0.1.0-demo (version code 1)
- Language: Kotlin 2.0, Java 17
- UI: Jetpack Compose and Material 3
- Local database: Room
- min SDK 26 (Android 8), compile and target SDK 35
- Android Gradle Plugin 8.7.3

## Permissions

- Notifications
- Vibrate

## What this demo includes

- A big GONG button, the 3-minute cooldown, position chips, and a ceremony overlay
- A two-person demo circle (Sam and Alex), 6-digit invites (3-day expiry), and a join link of the form `sexgong://join/CODE`
- History list and calendar, stats, and a home-screen widget
- Tabs: Gong, History, Stats, and Circle

## What's in this folder

- `app/` — the Android app source

## How to build

1. Install Android Studio (it includes the Android SDK). You also need Java 17.
2. This project does not include the usual `gradlew` helper. The first time you open the folder in Android Studio, it may offer to add a Gradle wrapper — say yes. If you build from the command line, install Gradle 8.11 or newer yourself.
3. Add a short gong sound named `classic_gong.wav` at `app/src/main/res/raw/classic_gong.wav`. Without that file, the project will not compile.
4. Android Studio will create a `local.properties` file that points at the SDK. Never commit that file.
5. In Android Studio: Build > Build Bundle(s) / APK(s) > Build APK(s).
6. Sideload the debug APK onto a phone running Android 8 or newer. On Android 13 or newer, allow notifications when asked.

Do not create a Firebase project or a Play Store listing until you are ready. Never put passwords, API keys, or a Play signing keystore in this repo.

## To-do

- Add the missing gong sound and a Gradle wrapper so a build can complete
- Decide the final Play Store application id
- Decide whether the 3-minute cooldown is global or per person (the demo uses global per sender)
- Decide whether gong history stays on
- Decide whether the widget defaults to the last people gonged, or the whole circle
- Confirm whether a Play developer account is already set up
- Later, when you are ready: Firebase, then Play Store testing
