# Cadence Regular Maintenance & Update Guide

Cadence does not require constant weekly patches, but because it interfaces with Spotify's Web Player protocol, Widevine DRM, and YouTube Music/NewPipe, the items below should be checked and updated periodically.

---

## 1. Web Player Identity & Protocol (`EngineConfig`)
- **File:** `base/engine/src/commonMain/kotlin/app/myspoti/engine/EngineConfig.kt`
- **When to update:** Every few months, or immediately if Spotify starts rejecting requests (`400`/`403`/`426`), failing registration, or throttling audio licences (`429`).
- **What to update:**
  - `appVersion` (`spotify-app-version` / `client_version`)
  - `buildVersion` (`play_origin.feature_version`)
  - `sdkVersion` & `sdkBuild` (`harmony` player SDK version)
  - `browserVersion` & `userAgent` (fallback browser identity when not overridden by the live WebView)

## 2. Spotify GraphQL Operations (`GqlOps`) & `spclient` Endpoints
- **Area:** `base/api-spotify/` (`GqlOps` persisted query table and response models)
- **When to update:** When Home, Search, Library, Artist/Album pages, or Lyrics suddenly stop loading or return GraphQL hash/field errors.
- **What to update:**
  - Persisted query SHA-256 hashes and operation names used by Spotify's Web Player.
  - Any renamed/restructured JSON fields in `spclient` / GraphQL responses.

## 3. Ad Blocker & Ad-Skip Handling
- **Files:**
  - `base/engine/src/commonMain/kotlin/app/myspoti/engine/NativeEngine.kt` (`contentType == "AD"` skip & post-ad queue recovery)
  - `base/api-spotify/src/main/kotlin/app/myspoti/spotify/bridge/AdBlock.kt` (bundled host/path rules for external Spotify Connect devices)
- **When to update:**
  - Only if ads start playing instead of skipping (`NativeEngine` ad detection/skip rules), or if new ad/tracker domains slip through when casting to external Spotify Connect devices (`AdBlock` bundled rule list).

## 4. Widevine DRM & Native Playback Stack
- **Files:**
  - `base/engine-android/src/main/kotlin/app/myspoti/engine/android/Media3DrmPlayer.kt`
  - `base/engine-android/src/main/kotlin/app/myspoti/engine/android/SegmentDataSource.kt`
- **When to update:**
  - When new Android OS versions change `MediaDrm` / `DefaultDrmSessionManager` behavior, or when Spotify changes `file_ids_mp4` / seektable / CDN header requirements.

## 5. Music Videos & YouTube Extractor (`NewPipeExtractor`)
- **Area:** `base/newpipe-extractor/` & `base/app/src/main/java/com/music/spotui/video/`
- **When to update:** Whenever YouTube changes stream signatures/client parameters and music video playback stops resolving.
- **What to update:** Sync `newpipe-extractor` to the latest upstream release.

## 6. Core Android & Networking Dependencies
- **Area:** `base/gradle/libs.versions.toml` & `base/app/build.gradle.kts`
- **When to update:** Periodically for security, bug fixes, and new Android API targets (`targetSdk`).
- **Key libraries to keep current:**
  - `androidx.media3` (`ExoPlayer`, `Media3` DRM/UI/Session)
  - `androidx.webkit` (WebView `MULTI_PROFILE`, `USER_AGENT_METADATA`, `REQUESTED_WITH_HEADER_ALLOW_LIST`)
  - `OkHttp` / `Cronet` / `RustAudioTransport`
  - Compose & Material 3 libraries

## 7. GitHub Release Asset Naming (In-App Updater)
- **File:** `base/app/src/main/java/com/music/spotui/data/api/UpdateChecker.kt`
- For one-tap **in-app download & install** to work, GitHub release assets must be named:
  - `Cadence-<version>-ARMv8.apk` (`arm64-v8a`)
  - `Cadence-<version>-ARMv7.apk` (`armeabi-v7a`)
  - *(For beta releases: `Cadence-Beta-<version>-ARMv8.apk` / `ARMv7.apk`)*
- Gradle's `:app:releaseApks` task (or manual rename from `app-arm64-v8a-release.apk` / `app-armeabi-v7a-release.apk`) produces these exact filenames.

