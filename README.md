# STILL — Offline Meditation App for Android

A calm, minimalist, 100% offline Android meditation app built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

- **Zero `INTERNET` permission** — no account, no tracking, no ads
- **Morning Linen & Evening Moss** curated day/night themes
- **Real-time procedural offline audio engine** (`AudioTrack` PCM synthesis) for all 8 ambient tracks:
  - *Instrumental*: Soft piano, Warm strings, Gentle harp
  - *Nature & Monsoon*: Soft rain, Gentle ocean, Flowing river, Forest birds, Monsoon forest
- **Add from phone** — import local audio tracks via Android's `OpenDocument` picker
- **Voice guidance & auto-ducking** — Android `TextToSpeech` (Female/Male) that automatically softens background audio while speaking
- **Frosted Material 3 bottom sheets**, sliding segmented duration selector (`3`, `5`, `10 min`), live breathing orb with circular progress ring, accidental-end guard, and singing bowl start/end chimes

## Download APK

Download **[STILL.apk](https://github.com/mrupeshjobs-debug/still-meditation-android/raw/main/releases/STILL.apk)** (1.2 MB, R8-shrunk, signed) and install it on any Android 8.0+ (`minSdk 26`) device.

## Build From Source

1. Open this folder in **Android Studio** (JDK 17 / Android SDK 35).
2. Let Gradle sync, then run on an emulator or device.
3. Or from the command line:
   ```bash
   gradle assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
   ```

> **Note:** `settings.gradle.kts` places Google's Maven Central mirror (`maven-central.storage-download.googleapis.com`) ahead of `mavenCentral()` for reliable dependency resolution.
