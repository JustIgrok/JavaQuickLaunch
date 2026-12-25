# Java QuickLaunch

Companion Android app for creating home-screen shortcuts for individual Minecraft Java profiles in Zalith Launcher 2.

## Current milestone: 0.2.0 beta

- Dark purple interface and custom launcher icon.
- Creates one Android home-screen shortcut per entered Zalith profile name.
- Shortcut opens Zalith Launcher 2 and requests an opt-in Accessibility Service to find the matching profile card and activate its Launch button.
- Accessibility permission is enabled manually by the user in Android Settings.

## Important limitations

Zalith Launcher 2 does not currently expose a public external API for selecting and launching a profile. This beta uses Android Accessibility instead. It depends on Zalith's visible UI text and accessibility hierarchy; it may need adjustment for different Zalith versions, languages, screen layouts, or card layouts. The service only acts inside the Zalith package and only after the user explicitly enables it.

The app does not read Zalith private files, use hidden Android APIs, or bypass Android security controls. If the matching profile or Launch control cannot be identified, it does not guess or click unrelated controls.

## Build

JDK 17, Android SDK 35, Gradle 8.9:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`
