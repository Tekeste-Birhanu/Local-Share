# LocalShare

LocalShare is an offline Android file-sharing app. It uses a temporary local Wi-Fi network to send the same files to multiple connected devices, with separate progress and controls for each recipient. It requires no internet connection, cloud storage, account, or backend.

## Planned MVP

- Choose **Send** to start a temporary network, or **Receive** to scan the creator's QR code and join it.
- Send photos, videos, audio, documents, folders, and APKs from user-installed apps.
- Pause, resume, cancel, and retry transfers per recipient.
- Save completed items under `Documents/LocalShare` and manage them in the in-app file manager.

## Documentation

- [Product requirements](docs/PRD.md)
- [Application flows](docs/APP_FLOW.md)
- [Design and UX](docs/DESIGN.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Data schema](docs/SCHEMA.md)
- [Implementation tasks](docs/TASKS.md)
- [Agent instructions](AGENTS.md)

## Technology

- React Native, Expo, and TypeScript for the app UI
- Kotlin native module for Android networking, transfer, and file operations
- Android Room with SQLite for resumable partial-file metadata
- SAF and app-private persistent storage for received content and incomplete data

## App versioning

Version the app from the first build. Use a readable app version such as `1.0.0` and set Android's integer `versionCode`; increment `versionCode` for every release.

## Project status

The Expo app scaffold and Android-only Kotlin Expo module are in place. A debug build was installed and opened on a physical Android API 37 device. The initial build used Android `minSdk=24`, so the API 29 minimum is being corrected through Expo build properties and must be verified by rebuilding. Setup is tracked in `T1.1` in [TASKS.md](docs/TASKS.md); the Home screen is the next app feature.

There is no REST API or backend. Devices discover and transfer directly over the temporary local network using the protocol described in [ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Local Android setup

- Requirements: Android Studio with the Android SDK and NDK, JDK 17, Node.js 24, npm, and an Android device with USB debugging enabled (or a configured emulator).
- The verified device was Android API 37. API 29 compatibility still needs a device or emulator check.
- Expo Go does not include LocalShare's custom native module; use a development build.

From PowerShell:

```powershell
cd D:\Projects\local-share\app
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:JAVA_HOME = (Split-Path (Split-Path (Get-Command javac).Source))
adb devices
npx expo run:android
```

The phone must appear with status `device` in `adb devices`. The command starts Metro, builds the Android app, installs it, and opens it on the connected device. The first build may take a long time while Gradle downloads Android dependencies. Expo generates the Android project during Prebuild; native module source remains under `app/modules/localshare-native`.

The app version is `1.0.0` with Android `versionCode` 1. Increment the version code for each release. Package versions are recorded in `app/package.json` and locked in `app/package-lock.json`.
