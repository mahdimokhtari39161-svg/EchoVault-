# EchoVault
A modern, light-themed Android voice recorder built with Kotlin and Jetpack Compose.

## Features
- One-tap recording with a visible Android microphone foreground-service notification
- AAC audio in M4A format (48 kHz)
- Recordings list, playback, sharing and deletion
- Quick Settings tile for user-initiated recording
- Light lavender interface

## Build
Open this project in Android Studio (Koala or newer) and run the `app` configuration, or use GitHub Actions:
1. Open **Actions** in this repository.
2. Select **Build Android APK** and run the workflow.
3. Download the `EchoVault-debug-apk` artifact from the completed run.

The APK is a debug build. It has not been tested on every device. Android displays a persistent notification while recording; this app does not hide recording indicators or support covert recording.
