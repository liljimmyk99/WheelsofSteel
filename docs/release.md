# Release build and signing

Covers issue #30 (signed release APK/AAB). Session history is Later priority and is not built.

## What the build does

`app/build.gradle.kts` defines a `release` build type with R8 (`isMinifyEnabled`) and `isShrinkResources`, not debuggable. Keep rules live in `app/proguard-rules.pro` (kotlinx.serialization, Ktor, Media3 session service, and `@JavascriptInterface` methods used by the YouTube bridge in `NowPlaying/View/components/YouTubePlayerView.kt`).

Signing is applied only when all four values exist. Each is read from `local.properties` first, then from an environment variable of the same name:

| Key | Meaning |
| --- | --- |
| `RELEASE_STORE_FILE` | path to the keystore |
| `RELEASE_STORE_PASSWORD` | keystore password |
| `RELEASE_KEY_ALIAS` | key alias |
| `RELEASE_KEY_PASSWORD` | key password |

If any is missing, `assembleRelease` still succeeds and produces `app-release-unsigned.apk`. The YouTube key (`youtube.api.key` or `YOUTUBE_API_KEY`) is baked into `BuildConfig` the same way; set it before building or YouTube lookups are disabled.

## Create a keystore (once, keep it private)

```bash
keytool -genkeypair -v -keystore jukebox-release.jks -alias jukebox \
  -keyalg RSA -keysize 4096 -validity 10000
```

Store it outside the repo (`*.jks` and `*.keystore` are git-ignored anyway) and back it up: losing it means you cannot update the app on Play. Never commit it.

## Build locally

Add to `local.properties` (git-ignored):

```
RELEASE_STORE_FILE=/absolute/path/jukebox-release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=jukebox
RELEASE_KEY_PASSWORD=...
```

```bash
./gradlew assembleRelease bundleRelease
```

Outputs: `app/build/outputs/apk/release/` and `app/build/outputs/bundle/release/app-release.aab`.

## CI

Store the keystore as a base64 secret, decode it to a temp file in the job, and export the four `RELEASE_*` variables plus `YOUTUBE_API_KEY` from CI secrets:

```bash
echo "$RELEASE_KEYSTORE_B64" | base64 -d > "$RUNNER_TEMP/release.jks"
export RELEASE_STORE_FILE="$RUNNER_TEMP/release.jks"
```

## Verified vs not

Verified (unsigned, no secrets): `assembleRelease bundleRelease` succeed; the release APK contains `assets/guest/*` and is not debuggable; R8 mapping keeps the `Bridge` `@JavascriptInterface` method names; no API key string is in git; `assembleDebug test lint` pass.

Not verified: a signed build (no keystore was created); installing or running the minified APK on a device or emulator (so R8 effects on Ktor, serialization, Media3 and the WebView bridge at runtime are untested, run a full smoke test of join, queue, local and YouTube playback before shipping); Play Console upload.
