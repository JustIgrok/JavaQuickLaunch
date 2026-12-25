# Java QuickLaunch

Companion Android app for creating home-screen shortcuts that open Zalith Launcher 2.

## Current milestone: 0.1.0

- Detects the official Zalith Launcher 2 package: `com.movtery.zalithlauncher.v2`.
- Requests a pinned Android home-screen shortcut for a user-entered build label.
- Opens Zalith Launcher 2 through its exported splash activity.
- Builds a debug APK through GitHub Actions.

## Important limitation

This first milestone does **not** yet launch a selected Minecraft profile directly. Inspection of the current upstream Zalith Launcher 2 manifest shows that `SplashActivity` is exported, while `MainActivity` is not exported. The splash activity currently handles launcher startup and import intents; no public external profile-selection contract has been confirmed.

The shortcut therefore opens Zalith, but does not silently select or start the named profile. The next milestone is to investigate a safe integration route (upstream-supported deep link/API or a compatible opt-in bridge). We must not access Zalith's private app data or use Android hidden APIs.

## Build

Requires JDK 17 and Android SDK 35. With Gradle 8.9:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`
