<p align="center">
  <img src="frontend/logo-coral-sunset-transparent.png" alt="Fahmusic" width="280">
</p>

<p align="center">
  A standalone music platform and live radio app for Android, built with Kotlin and Jetpack Compose.
</p>

<p align="center">
  <a href="https://github.com/fahm-codes/Fahmusic/releases/latest">
    <img alt="Latest release" src="https://img.shields.io/github/v/release/fahm-codes/Fahmusic?display_name=tag&label=release">
  </a>
  <a href="https://github.com/fahm-codes/Fahmusic/actions/workflows/build-apk.yml">
    <img alt="Android build" src="https://img.shields.io/github/actions/workflow/status/fahm-codes/Fahmusic/build-apk.yml?branch=main&label=android%20build">
  </a>
  <img alt="Platform: Android 7.0+" src="https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin and Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white">
  <a href="LICENSE">
    <img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue.svg">
  </a>
</p>

<p align="center">
  <a href="https://github.com/fahm-codes/Fahmusic/releases/latest/download/Fahmusic.apk"><strong>Download latest APK</strong></a>
  · <a href="https://github.com/fahm-codes/Fahmusic/releases">All releases</a>
  · <a href="#features">Features</a>
  · <a href="#installation">Installation</a>
  · <a href="https://github.com/fahm-codes/Fahmusic/issues/new">Report a bug</a>
</p>

---

- Built by **FahmCodes / Md Fahmid Hasan Sunny** · `v1.1.8`
- **SimpMusic-style YouTube Music InnerTube** search (`SONGS` / `ALBUMS` / `ARTISTS`), official Artist Profile discography, and full-length seekable audio streams (`VISIONOS` + verified `visitorData`, NewPipe Extractor fallback).
- **Audio Clarity Optimization:** Strictly prefers highest-bitrate **Opus (`itag=251`)** → **AAC (`itag=140`)**, clean `USAGE_MEDIA` / `AUDIO_CONTENT_TYPE_MUSIC` stereo output, optional **Volume Normalization (Off by default)**, and active codec/bitrate display.
- **Spotify-Style Song Credits & Synced Lyrics:** Credits sheet (YouTube Music + MusicBrainz fallback, locally cached), live 1-line synced lyric under album art (LTR/RTL safe), duration-matched LRCLIB sync with `-0.5s`/`+0.5s` nudge, and **Instagram Story Share card**.
- Private in-app offline storage (no public file manager clutter), in-app APK updater with old APK cleanup, and 3x Shake-to-Report GitHub Issues.
- 4 switchable Liquid Glass themes (Coral Sunset default, Electric Indigo, Sunset Amber, Cobalt Tangerine) with Dark/Light mode and Region & Age profile.

---

Fahmusic is a free Android music player for global and Bengali music, auto-generated radio, and personal libraries. Streaming requires an internet connection; playlists, credits/lyrics caches, and downloaded audio are stored privately on the device.

## Features

- Original-only YouTube Music InnerTube search, official **Artist Profile** (`All Songs`, `Albums`, `Singles`, `Start Radio`), and expanded Home/Radio suggestions.
- High-clarity background playback and lock-screen controls with Media3 ExoPlayer (Opus `itag=251` priority, optional Volume Normalization).
- Auto-generated **Song Radio**, **Artist Radio**, endless Up Next queue, shuffle, repeat, and sleep timer.
- **Wrapped 2026** animated dashboard & story summary, local playlists with custom covers, liked songs, and listening history.
- Private offline downloads, live 1-line & full **Synced Lyrics** (duration-matched LRCLIB + manual offset nudge), **Song Credits** sheet (InnerTube + MusicBrainz), and **Instagram Story Share**.
- Automatic and manual in-app update checks for compatible releases.

## Installation

1. Download the [latest Fahmusic APK](https://github.com/fahm-codes/Fahmusic/releases/latest/download/Fahmusic.apk), or choose a version from [All releases](https://github.com/fahm-codes/Fahmusic/releases).
2. Open the downloaded APK on your Android device and follow Android's install prompts. Android may ask you to allow APK installation from the app you used to download it.

### Updating from v1.0.0

The old v1.0.0 debug build and the v1.1.0 release APK use different signing keys, so Android cannot install v1.1.0 over that old build. Back up any data you need, uninstall v1.0.0 once, then install the release APK. The old build has no update checker.

For v1.1.0 and later, install updates over the existing app when Android prompts you; do not uninstall first. Keeping the same signing key allows Android to preserve app data.

## In-app updates

Fahmusic checks GitHub Releases when the app starts while online. You can also check manually from **Your updates**. If a newer version is available, the app offers the APK download. Android still requires the user to confirm installation; updates are not installed silently.

## Building from source

Open `android-app/` in Android Studio and build the `app` target, or use the included Gradle build configuration with an installed Android SDK.

GitHub Actions also builds a debug APK for pushes to `main`. Pushing a version tag such as `v1.2.0` runs the signed release build and attaches `Fahmusic.apk` to a GitHub Release.

## Publishing a release (maintainers)

### Create and protect the signing key

Create a keystore once on a trusted computer. Keep a secure backup and never commit or share the keystore or its passwords.

```powershell
keytool -genkeypair -v -keystore "$HOME\fahmusic-release.jks" -alias fahmusic -keyalg RSA -keysize 2048 -validity 10000
$env:FAHMUSIC_KEYSTORE_BASE64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\fahmusic-release.jks"))
Set-Clipboard -Value $env:FAHMUSIC_KEYSTORE_BASE64
```

In the repository's **Settings → Secrets and variables → Actions**, add these repository secrets:

| Secret | Value |
| --- | --- |
| `FAHMUSIC_KEYSTORE_BASE64` | Base64 value copied to the clipboard above |
| `FAHMUSIC_KEYSTORE_PASSWORD` | Keystore password |
| `FAHMUSIC_KEY_ALIAS` | `fahmusic` |
| `FAHMUSIC_KEY_PASSWORD` | Key password; use the keystore password if you chose it when creating the key |

Never put the keystore file, its Base64 contents, or any secret values or passwords in this README, source code, issues, or commits. Enter the real values only in GitHub Actions Secrets.

Use the same keystore for every release. If the key is lost or replaced, users will not be able to install future APKs as in-place updates.

### Publish a tagged release

1. Increase `versionCode` and update `versionName` in `android-app/app/build.gradle.kts`, and update the version and feature notes in `README.md` (plus `backend/main.py`, `frontend/index.html`, `frontend/preview.html`, and `frontend/app.js`). Keep the `applicationId` and signing key unchanged.
2. Commit and push the changes to `main`.
3. Create and push a matching version tag:

   ```powershell
   git tag v1.2.0
   git push origin v1.2.0
   ```

4. Check the **Actions** tab. When the workflow succeeds, the signed APK is attached to the GitHub Release.

## Repository layout

- `android-app/` — Native Android app (Kotlin, Jetpack Compose, Media3).
- `.github/workflows/build-apk.yml` — Debug and signed release builds.
- `frontend/` and `backend/` — Web preview and supporting backend.

## License

This project is licensed under the [MIT License](LICENSE) — Copyright (c) 2026 Md Fahmid Hasan Sunny (`fahm-codes`).
