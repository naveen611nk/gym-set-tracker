# Gym Set Tracker (Android)

Offline-first Android workout & set tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room SQLite**, and a **Foreground Service + AlarmManager** rest timer.

## Features Implemented
- **Profile & Split:** Default 73 kg body weight (editable from header), pre-populated 6-day split with **Wednesday – Back + Biceps** ready to use, plus full Routine Editor (add/edit/delete/reorder days & exercises).
- **Active Workout Flow:** Live progress bar (`completed/total sets`), smart weight/reps pre-fill from previous sessions, `0.5 / 2.5 kg` and `1 rep` steppers, haptic feedback on set recording, auto-advance to next set/exercise, Today's Exercise List with `"Open"` jump buttons, Chronological Recorded Sets Log with edit/delete, and safe two-tap `"Reset this day's workout"`.
- **Native Rest Timer & Lock-Screen Alerts:** Foreground service countdown (`-15s`, `+15s`, `Skip` both in-app and from notification actions) backed by `AlarmManager` + high-priority sound/vibration alert when screen locks or app is backgrounded, plus `"Keep screen awake during live workout"` toggle.
- **Offline Persistence, History, PRs & Backup:** Room database, progressive overload hint chip, Workout History with total session volume, Exercise Personal Records (heaviest weight & best single-set volume), one-tap `"Copy Summary"`, and JSON Export/Import via Android Storage Access Framework.

## How to Build & Install the APK

### Option 1: Android Studio (Recommended)
1. Open the `gym-set-tracker` folder in **Android Studio** (Ladybug / Koala or newer with JDK 17 & Android SDK 35).
2. Let Gradle sync automatically.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Install the generated APK from `app/build/outputs/apk/debug/app-debug.apk` onto your Android phone (or click **Run** over USB/Wi-Fi ADB).

### Option 2: Command Line (with JDK 17 + Gradle 8.9 + Android SDK)
```bash
# Generate wrapper jar if building from CLI without Android Studio
gradle wrapper --gradle-version 8.9

# Run unit tests
./gradlew testDebugUnitTest

# Build installable Debug APK
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Build Release APK (sign with your keystore for Play/sideload release)
./gradlew assembleRelease

# Install onto a connected Android device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Option 3: GitHub Actions CI (Zero Local Setup)
Push `gym-set-tracker` to a GitHub repository. The included `.github/workflows/build-apk.yml` workflow automatically runs unit tests and uploads `gym-set-tracker-debug-apk` and `gym-set-tracker-release-apk` as downloadable workflow artifacts.
