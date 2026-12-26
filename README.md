# Clock

A D-pad-first clock app for the Qin F21 Pro (2.8" 640x480 portrait, LineageOS): alarms, timer,
stopwatch, world clock. Written from scratch (not a fork of LineageOS DeskClock), styled like a retro-futurist
terminal: teal on pitch black.

## Build
Open this folder in Android Studio (Hedgehog or newer, JDK 17) and press Run, or from a shell with
Gradle 8.7+ installed: `gradle assembleRelease`. The APK ends up in `app/build/outputs/apk/release/`.
It is signed with the debug key so it installs directly (`adb install app-release.apk`).
Min SDK 30 (Android 11 / LineageOS 18.1), target SDK 30.

## Releases (GitHub Actions)
Every push to `main` builds a signed APK and publishes it as a GitHub Release
(`.github/workflows/build-apk.yml`). To update the phone, download the newest APK from Releases
and open it: it installs over the old version and keeps your alarms.

That works because every build is signed with the same key and has a higher version code
(`versionCode` = the workflow run number). The key lives in repo secrets:
`KEYSTORE_BASE64` (the .jks, base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`. Keep a backup of the
.jks somewhere safe: if it is lost, future builds can't update installed copies (you would have
to uninstall first, which deletes the alarms). Never commit it.

Local `gradle assembleRelease` falls back to the debug key; don't mix a locally built APK with
the Releases ones, Android treats them as different signers.

## Keys
| Where | Keys |
|---|---|
| Everywhere | Left/Right: switch tab - Up/Down: move cursor - OK: activate - Back: up one level - Menu: Setup |
| Alarm list | OK: edit - 0: on/off |
| Alarm edit | Time row: Left/Right change field, digits type (auto-advance), OK next field. Repeat row: Left/Right move, OK or 1-7 toggle day. Name row: OK to type a name. Back saves |
| Timer | digits: set time - Up/Down: +/-1 min - OK: start/pause - Del or *: stop/clear |
| Stopwatch | OK: start/stop - Up or #: lap - Down or *: reset |
| World | OK twice on a city removes it |
| Ringing | OK: dismiss - Back: snooze - volume, power or end-call keys: snooze too |

## Ring screen
The screen wakes when an alarm or timer rings, and the ring screen shows over the lock screen. While
you are using the phone, Android shows a banner with Snooze and Dismiss instead. If the alarm list
shows "! ALLOW RING SCREEN", select it and grant what it asks for.
Apps cannot read the power key, so the app treats "screen turned off while ringing" as that key.

## Battery
- No background service, no polling. Every wake-up is one `AlarmManager.setAlarmClock()` entry.
- The ringing service exists only while something rings, with a bounded wake lock.
- Tickers (timer 4/s, stopwatch 20/s, world clock and header clock 1/s) run only while that tab is on screen.
- No images, no database, no network. Libraries: Material Components only.

## Theme
`res/values/themes.xml` (light) and `res/values-night/themes.xml` (dark) define the
Material 3 color roles. `Theme.java` reads those roles, so changing the palette is XML-only.
Setup tab: Dark / Light / System.

## Known limits
- Snooze does not survive a reboot (alarms and timers do).
- English strings are hardcoded to keep the app small.
- Android 14+ may ask you to allow full-screen notifications for the ring screen.

The font is Cascadia Mono by Microsoft, under the SIL Open Font License (`app/src/main/assets/OFL.txt`).

Three home screen widgets: 4 × 2 (time with seconds, date, next alarm), a 4 × 1 strip and a
2 × 2 square. Tapping one opens the app.
