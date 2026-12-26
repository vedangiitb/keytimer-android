# Development notes

The Android app is a small native Kotlin + Jetpack Compose project.

- Main timer screen: `MainActivity.kt`
- Foreground timer, persistence, alarm scheduling and beeps: `TimerService.kt`
- Exact alarm entry point: `TimerReceiver.kt`
- Hardware volume-key controls: `AlarmActivity.kt`

GitHub Actions generates and commits the Gradle 8.9 wrapper on its first successful run. The workflow then builds `app-debug.apk` and uploads it as the `keytimer-debug-apk` artifact.
