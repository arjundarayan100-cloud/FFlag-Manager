# FFlag Manager Mobile

## Android 1.1.0

The Android build includes an optional Shizuku-assisted JSON staging action. It writes a selected, validated JSON object to `/data/local/tmp/ClientAppSettings.json`. This only stages the file; it does not verify that Roblox reads it or that any flag takes effect.

A touch-first mobile web companion for managing FastFlag configuration files.

## Publish the app

This repository includes the original mobile bundle in `FFlag-Manager-Mobile-v1.0.1.zip`. GitHub Actions extracts the bundle and publishes the app to GitHub Pages.

Before the first deploy:
1. Make this repository **Public** if your GitHub plan is Free.
2. Open **Settings → Pages** and set **Build and deployment → Source** to **GitHub Actions**.
3. Push to `main` (or run the **Deploy FFlag Manager Mobile** workflow manually).

The deployed site will have the app at the repository's GitHub Pages URL.

## Android installation

Open the published HTTPS site in Chrome on Android, then use Chrome's menu → **Add to Home screen** / **Install app**.

## Important Android limitations

This is a browser-based PWA, not a compiled APK. It manages configuration locally and imports/exports JSON files. A browser cannot read Roblox process memory or write directly into Roblox's private Android app storage. The Dumper panel is informational and does not claim to perform live scans or apply settings.

## Attribution

This is an independent community mobile companion, not an official Roblox app and not affiliated with Roblox Corporation. The supplied source archive preserves its original license and attribution notices.