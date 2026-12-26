# Building KeyTimer

The GitHub Actions workflow installs JDK 17, Gradle 8.14.9 and Android SDK 35, then builds the debug APK. The APK and generated Gradle wrapper files are uploaded as separate workflow artifacts.

To build locally after downloading the wrapper artifact into the repository root:
- macOS/Linux: `./gradlew assembleDebug`
- Windows: `gradlew.bat assembleDebug`

Alternatively, use the Gradle 8.14.9 installation configured in Android Studio.
