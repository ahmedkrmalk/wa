# الورديات بلس – Android WebView + Native Alarms

- The original `24_24_24.html` is copied unchanged to `app/src/main/assets/index.html`.
- `adhan.mp3` and `salawat.mp3` are bundled as Android raw resources.
- Kotlin JavaScript bridge implements `scheduleEvents`, `showNotification`, `openAlarmSettings`, and `onAppReady` expected by the original page.
- Native alarms use AlarmManager, notifications, a foreground media playback service, reboot/time-change rescheduling, and a stop action.

## Build
Open this folder in Android Studio or run `gradle assembleDebug` with JDK 17 and Android SDK 35 installed.
GitHub Actions builds the debug APK on push to `main`/`master` or manually from Actions.

## Notes
Android 12+ may require the user to grant exact-alarm access. Android 13+ requires notification permission. Battery optimization exemptions are user-controlled and device manufacturers may still impose background restrictions. This project does not promise alarms when the user force-stops the app from Android Settings.
