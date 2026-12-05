# 6. Native Android Mobile App (`android/` — Kotlin + Jetpack Compose)

A **100% standalone, offline-first native Android application** written in **Kotlin** with **Jetpack Compose (Material 3)**, **Android Storage Access Framework (SAF)**, and embedded **SQLite (WAL)** persistence.

## Features
- **Welcome & Onboarding (`WelcomeScreen.kt`)**: Select any local or SD card directory via Android's Storage Access Framework (`OpenDocumentTree`), or use the offline app workspace.
- **Dashboard Overview (`OverviewScreen.kt`)**: Indexed file counts, total size, per-category storage breakdown bars, and SQLite task run history.
- **Automatic File Organizer (`OrganizerScreen.kt`)**: Dynamic pattern routing (`{fileType}/{yearMonth}`, `{extension}/{year}`, `{fileType}`, `{yearMonth}/{fileType}`) with Dry Run preview and local SAF/File execution.
- **Duplicate Cleaner (`DuplicatesScreen.kt`)**: Two-phase size pre-filtering + SHA-256 content hashing with **Keep Oldest** / **Keep Latest** selectors and safe cleanup.
- **Health Matrix & Plans (`HealthAndPlansScreen.kt`)**: Device SQLite WAL check, storage headroom, ART/JVM heap guard, quota usage, and **Freemium / Basic / Pro / Max** plan selector.

## Requirements
- JDK 17+
- Android SDK (`compileSdk 35`, `minSdk 26`, `targetSdk 35`)

## Build & Test Commands

**Windows:**
```cmd
deploy\mobile-android\build-apk.bat
```

**macOS / Linux:**
```bash
bash deploy/mobile-android/build-apk.sh
```

Or directly from `android/`:
```bash
./gradlew testDebugUnitTest assembleDebug
```
Output APK: `android/app/build/outputs/apk/debug/app-debug.apk`
