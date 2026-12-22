# Qin Clock

A D-pad-first clock app for the Qin F21 Pro (2.8" 640x480 portrait, LineageOS): alarms, timer,
stopwatch, world clock. Written from scratch (not a fork of LineageOS DeskClock), Material 3 theme.

## Build
Open this folder in Android Studio (Hedgehog or newer, JDK 17) and press Run, or from a shell with
Gradle 8.7+ installed: `gradle assembleRelease`. The APK ends up in `app/build/outputs/apk/release/`.
It is signed with the debug key so it installs directly (`adb install app-release.apk`).
Min SDK 30 (Android 11 / LineageOS 18.1), target SDK 30.

## Keys
| Where | Keys |
|---|---|
| Everywhere | Left/Right: switch tab - Up/Down: move cursor - OK: activate - Back: up one level - Menu: Setup |
| Alarm list | OK: edit - 0: on/off |
| Alarm edit | Time row: Left/Right change field, digits type (auto-advance), OK next field. Repeat row: Left/Right move, OK or 1-7 toggle day. Back saves |
| Timer | digits: set time - Up/Down: +/-1 min - OK: start/pause - Del or *: stop/clear |
| Stopwatch | OK: start/stop - Up or #: lap - Down or *: reset |
| World | OK twice on a city removes it |
| Ringing | OK: snooze (focused first) - Down, OK: dismiss - volume keys: snooze |

## Battery
- No background service, no polling. Every wake-up is one `AlarmManager.setAlarmClock()` entry.
- The ringing service exists only while something rings, with a bounded wake lock.
- Tickers (timer 4/s, stopwatch 20/s, world clock 1/min) run only while that tab is on screen.
- No images, no database, no network. Libraries: Material Components only.

## Theme
`res/values/themes.xml` (light) and `res/values-night/themes.xml` (dark, "Ember") define the
Material 3 color roles. `Theme.java` reads those roles, so changing the palette is XML-only.
Setup tab: Dark / Light / System.

## Known limits
- Snooze does not survive a reboot (alarms and timers do).
- English strings are hardcoded to keep the app small.
- Android 14+ may ask you to allow full-screen notifications for the ring screen.
