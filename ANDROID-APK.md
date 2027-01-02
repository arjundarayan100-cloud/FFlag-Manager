# Android APK build

The Android app is a native Java shell around the supplied mobile web workspace. It embeds the web files in the APK and uses Android's document picker for JSON import/export.

## Build

1. Push changes to `main`, or run **Build Android APK** from Actions.
2. Open the completed workflow run and download the `FFlag-Manager-Mobile-debug-apk` artifact.
3. Extract the downloaded artifact ZIP and install `app-debug.apk` on Android.

The APK is a debug-signed test build. It can be installed directly, but it is not a Play Store release build.

## Features in this first APK

- Embedded mobile UI and local workspace storage.
- Android file picker for importing JSON.
- Android save dialog for exporting JSON and backups.
- Android clipboard integration.
- Bottom-centre rocket button that detects installed, launcher-visible Roblox variants and opens the selected app.
- Shizuku JSON staging to `/data/local/tmp/ClientAppSettings.json`.

## Current limits

This app does not read Roblox process memory, modify Roblox private app storage, or inject flags into a running game. The rocket button launches Roblox; it does not make Roblox consume the staged file. Android Roblox may ignore the file in `/data/local/tmp`, and Roblox only recognises locally configurable flags that it permits. Direct application of flags to Roblox's private app storage is not included.

## License and attribution

The bundled FFlag Manager Mobile code includes its original license and required notice. See the archive's `LICENSE` and `LICENSE-ORIGINAL.txt` files.
