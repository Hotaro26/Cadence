<p align="center">
  <img src="icon/cadence_icon.png" width="220" height="220" alt="Cadence Logo" style="border-radius: 44px;" />
</p>

<h1 align="center">Cadence</h1>

<p align="center">
  <strong>Fast, Native-Grade Spotify Music Client with Material 3 Expressive Design settings while preserving spotify ui</strong>
</p>

<p align="center">
  <a href="https://github.com/Hotaro26/Cadence/releases"><img src="https://img.shields.io/github/v/release/Hotaro26/Cadence?color=1DB954&style=flat-square" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.0+" />
  <img src="https://img.shields.io/badge/UI-Material%203%20Expressive-4285F4?style=flat-square" alt="Material 3 Expressive" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg?style=flat-square" alt="License: GPL-3.0" /></a>
</p>

<p align="center">
  <a href="#overview">Overview</a> &bull;
  <a href="#get-started">Get Started</a> &bull;
  <a href="#features">Features</a> &bull;
  <a href="#screenshots">Screenshots</a> &bull;
  <a href="#technical-specifications">Tech Stack</a> &bull;
  <a href="#building-from-source">Building</a> &bull;
  <a href="update.md">Maintenance</a> &bull;
  <a href="#support">Support</a>
</p>

---

## Overview

**Cadence** is a fast, privacy-respecting Android music client built for responsive native playback, dynamic Material You (Monet) theming, and clean everyday listening.

Instead of playing audio inside a heavy browser wrapper, Cadence pairs an authenticated Spotify session with a **native Media3 (`ExoPlayer`) + Widevine DRM engine** for low-latency playback, gapless track transitions, background reliability, and Android Auto support.

> [!NOTE]
> Forked from [Revera](https://github.com/caruno-git/Revera) and [Myspoti](https://github.com/kota-zo/myspoti) under the **GNU General Public License v3.0 (GPL-3.0)**.

---

## Get Started

### What You Need
* **Android 10 (API 29)** or higher.
* **One Spotify account** (a **free** account works—no Premium required; Premium accounts are also supported).
* Internet connection for streaming (or offline downloads for offline playback).

### Quick Setup
1. **Download & Install**: Grab the latest `arm64-v8a` (most modern phones) or `universal` APK from [**Releases**](https://github.com/Hotaro26/Cadence/releases).
2. **Sign In**: Open Cadence and sign in directly on Spotify's official login page (email/OTP or password). Cadence never sees or stores your password.
3. **Permissions**: Grant **Notifications** (for the Android media player card) and **Unrestricted Battery / Background usage** so playback doesn't stop when the screen turns off.
4. **Optional Setup**: Tap the **Onboarding setup** pill if you want to customize Classic vs. Immersive look and preferences right away.

> [!TIP]
> **Ad-free on your phone:** When playing directly on your phone, Cadence detects `AD` queue items before they load and skips straight to the next song without fetching ad audio.

---

## Features

### Native-Grade Playback Engine
* **Gapless Pre-Queued Transitions**: Preloads the next track's first audio segment and Widevine DRM session ahead of time so track switches and auto-advance are near-instant.
* **Fast Startup & Skipping**: `0 ms` first-tap Next/Previous dispatch, `150 ms` startup buffer with `readyPrefix` in memory, startup Widevine warmup, and 1-chunk background read-ahead.
* **Smooth Scrubbing & Seek Shimmer**: Spotify-like glowing progress stream effect while buffering or seeking, with synchronized state reporting so rapid Next + seek never rolls back.
* **Zero-Flicker Artwork & Lyrics**: Preloads next/previous album covers and retains artwork bitmaps across transitions so covers and lyrics cards never blink.

### Material 3 Expressive UI
* **Brik-Inspired Settings & Profile Sheet**: Solid tonal segmented groupings, press-responsive corner morphing, compact layout, and an integrated Developer Info card.
* **Streamlined Search & Home**: Clean scrollable Search bar, optional **Solid top bar**, and toggles for **Friends Activity**, **What's New**, and **Music Videos**.

### Personalization & Branding
* **Monet Dynamic Color**: Adapts accent colors to your Android 12+ wallpaper palette.
* **Spotify Branding Toggle**: Dynamically switches launcher icon (adaptive + monochrome themed), app name, Android 12+ splash screen, and media notification icon between **Spotify** and **Cadence**.
* **Cached Profile Avatar**: Stores your avatar locally for instant startup display while refreshing in the background.

### In-App Updates
* Checks for new releases directly from [`Hotaro26/Cadence`](https://github.com/Hotaro26/Cadence/releases).

---

## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="screenshots/1_home.png" width="210" alt="Home Screen" /></td>
      <td align="center"><img src="screenshots/2_player.png" width="210" alt="Now Playing" /></td>
      <td align="center"><img src="screenshots/3_search.png" width="210" alt="Search" /></td>
    </tr>
    <tr>
      <td align="center"><img src="screenshots/4_settings.png" width="210" alt="Settings" /></td>
      <td align="center"><img src="screenshots/5_media_card.png" width="210" alt="Media Card" /></td>
      <td align="center"><img src="screenshots/6_lockscreen_media.png" width="210" alt="Lockscreen Media Player" /></td>
    </tr>
  </table>
</div>

---

## Technical Specifications

| Component | Stack / Details |
| :--- | :--- |
| **Language & Architecture** | Kotlin `2.0+`, Gradle Kotlin DSL, Kotlin Multiplatform (`engine`) |
| **UI Framework** | Jetpack Compose, Material 3 Expressive, Glide Compose, Palette API |
| **Audio & DRM Engine** | AndroidX Media3 (`ExoPlayer`), Widevine `DefaultDrmSessionManager`, Rust audio transport, AutoMix |
| **Networking & Bridge** | Kotlin Coroutines & Flow, OkHttp, Chromium / `androidx.webkit` runtime bridge |
| **Platform Support** | Min SDK `29` (Android 10) &bull; Target SDK `37` |

---

## Maintenance & Updates

See [update.md](update.md) for what needs periodic updates (`EngineConfig` Web Player identity, `GqlOps` GraphQL hashes, `AdBlock` rules, Widevine/Media3, and `NewPipeExtractor`).

---

## Building from Source

```bash
cd base
./gradlew :app:assembleDebug -Pabis=arm64-v8a
```

Generated APKs are placed in `base/app/build/outputs/apk/debug/`.

---

## Support

If you enjoy using **Cadence**, please consider giving the repository a **Star** on GitHub! It really helps the project grow and motivates continued updates, optimizations, and new features.

<p align="left">
  <a href="https://github.com/Hotaro26/Cadence">
    <img src="https://img.shields.io/github/stars/Hotaro26/Cadence?style=for-the-badge&logo=github&color=1DB954&label=Star%20Cadence" alt="Star Cadence on GitHub" />
  </a>
</p>

---

## License

Cadence is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)** &mdash; see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for details and upstream credits.

