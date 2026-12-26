# KeyTimer

A tiny native Android countdown timer with physical-button alarm controls.

## Behavior
- Choose hours, minutes and seconds, then start the countdown.
- When it expires, KeyTimer raises an alarm notification and repeatedly beeps.
- **Volume Down** stops the alarm.
- **Volume Up** restarts the same countdown duration.
- The alarm screen also has touch controls as a fallback.

## Build an APK

### Recommended: download the APK from GitHub Actions
Every push builds a debug APK. Open the repository's **Actions** tab, select the latest successful **Build KeyTimer APK** run, and download the `keytimer-debug-apk` artifact. Extract it and install `app-debug.apk` on your Android device.

### Build locally with Android Studio
1. Install Android Studio with Android SDK Platform 35 and JDK 17.
2. Open this repository as a project and let Android Studio sync the Gradle files.
3. Connect the phone with USB debugging enabled, then press **Run**; or use **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The project uses Gradle 8.14.9. If your Android Studio asks for a Gradle distribution, select Gradle 8.14.9.

## First-run Android settings
- Allow notifications.
- Allow **Alarms & reminders** / exact alarms when Android prompts. Without exact-alarm access, Android may deliver the alarm late in Doze mode.
- On Android 14+, allow **full-screen notifications** for KeyTimer if you want the alarm screen to appear over the lock screen. Otherwise the alarm notification still appears and can be tapped.
- Keep KeyTimer's battery usage unrestricted if your phone manufacturer's battery manager aggressively stops background apps.

## Hardware-key limitation
Android does not let ordinary apps globally intercept volume keys while another app is in front. KeyTimer captures Volume Down and Volume Up while its alarm screen is displayed. The power button remains controlled by Android; pressing it does not reset the timer.

## Permissions
The app has no network access. It uses notification, exact-alarm, foreground-service, full-screen-intent, and wake-lock permissions for its timer/alarm behavior.
