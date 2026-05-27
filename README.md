# FileWorld

FileWorld is an Android file-workspace app for local file tools. It accepts files from Android's picker/share sheet, classifies common formats, and provides offline utilities for conversion, compression, ZIP creation, output sharing, and app-scoped storage.

<p align="center">
  <img src="playstore/feature-graphic.png" alt="FileWorld feature graphic" width="85%" />
</p>

## Screenshots

| Workspace | Tools | Vault |
|---|---|---|
| ![Workspace](playstore/screenshots/01-workspace.png) | ![Tools](playstore/screenshots/02-tools.png) | ![Vault](playstore/screenshots/03-vault.png) |

## Highlights

- Android system picker and share-sheet file intake.
- Local image conversion to PNG.
- Local image compression to JPG.
- ZIP creation from selected files.
- App-scoped output storage without broad storage permissions.
- FileProvider-based sharing of generated outputs.
- Play Store listing, screenshots, privacy policy, data-safety notes, and release notes included.

## Tech Stack

- Kotlin
- Android SDK
- Jetpack / AndroidX
- FileProvider
- App-scoped storage
- Gradle Kotlin DSL

## Open In Android Studio

1. Open Android Studio.
2. Choose `Open` and select this repository folder.
3. Let Gradle sync.
4. Run the `app` configuration on an emulator or Android phone.

## Build

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug
```

The debug APK is generated at:

```txt
app\build\outputs\apk\debug\app-debug.apk
```

## Play Store Assets

Store listing drafts, screenshots, privacy policy, and data-safety notes are in `playstore/`.

Signing files and keystores are intentionally ignored.
