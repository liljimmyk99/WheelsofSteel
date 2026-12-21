# Architecture

The host app is a single-activity Jetpack Compose app (`MainActivity`) following MVVM, organised by screen.

```
app/src/main/java/com/wheelsofsteel/jukebox/
  MainActivity.kt
  HostHome/{Model,View,ViewModel}   host landing screen
  HostQueue/, NowPlaying/, HostSettings/   queue list, now playing (incl. YouTube player), host switches
  Shared/{Model,View,ViewModel,Service}   anything used by two or more screens
```

Playback, autoplay and the explicit filter are described in `docs/playback.md`.

Rules of thumb: Views are small stateless composables, ViewModels expose `StateFlow` state, and anything a second screen needs moves to `Shared` (see AGENTS.md rules 22 to 26).

## Build setup
- `minSdk`/`targetSdk` 36 (Android 16). `compileSdk` is 37.1 because the current Compose libraries require it.
- Versions live in `gradle/libs.versions.toml`.
- CI (`.github/workflows/ci.yml`) runs `./gradlew assembleDebug test lint`.
- The application id and namespace `com.wheelsofsteel.jukebox` is a guess; change it in `app/build.gradle.kts` and the package folders.
