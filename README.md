# Cadence

A fast, Material 3 Expressive Android music client built for responsive playback, dynamic Monet theming, and clean everyday listening.

> Forked from [Revera](https://github.com/caruno-git/Revera) and [Myspoti](https://github.com/kota-zo/myspoti) under the **GNU General Public License v3.0 (GPL-3.0)**.

---

## Features

- **Fast Native-Grade Playback**
  - Low-latency Media3 / ExoPlayer DRM playback (`300ms` initial playback buffer) with pre-warmed Widevine service certificates and non-blocking telemetry.
  - Preloaded next/previous album artwork with smooth skip transitions and flicker-free lyrics card rendering.
  - Coalesced progress seeking so rapid scrubbing stays responsive without stale track rollbacks.
- **Material 3 Expressive UI**
  - Solid tonal segmented settings cards with press-responsive corner morphing, clean section headers, and high-contrast pill tabs (inspired by [Brik](https://github.com/Hotaro26/brik)).
  - Streamlined onboarding: direct Spotify sign-in + permissions setup, with an optional **Onboarding setup** pill for the full customization flow.
- **Personalization & Branding**
  - **Monet Dynamic Color**: Uses your Android 12+ wallpaper accent color across both Classic and Immersive looks.
  - **Spotify Branding Toggle**: Switches the launcher icon (adaptive + monochrome themed), launcher label, welcome/about logo, and Android 12+ splash screen between **Cadence** and **Spotify**.
  - **Home Header Controls**: Toggles for **Friends Activity**, **What's New**, and **Solid top bar**.
  - **Cached Profile Avatar**: Stores your avatar locally for instant startup display while refreshing in the background.
- **In-App Update Checks**
  - Checks releases directly from [`Hotaro26/Cadence`](https://github.com/Hotaro26/Cadence).

---

## Tech Stack

- **Language & Build**: Kotlin, Gradle Kotlin DSL, Kotlin Multiplatform (`engine`)
- **UI**: Jetpack Compose, Material 3 Expressive, Glide Compose, Palette API
- **Audio & Media**: AndroidX Media3 (`ExoPlayer` + Widevine `DefaultDrmSessionManager`), Rust audio transport (`audio-transport-rust`), AutoMix analyzer
- **Networking & Concurrency**: Kotlin Coroutines & Flow, OkHttp, Chromium / WebView runtime bridge

---

## Building from Source

```bash
cd base
./gradlew :app:assembleDebug
```

The generated APKs are placed in `base/app/build/outputs/apk/debug/`.

---

## License

Cadence is free software licensed under the **GPL-3.0** — see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for details and upstream credits.
