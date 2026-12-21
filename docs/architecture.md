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

## Host screen layout
`HostHomeContent` (HostHome/View) is stateless and takes two slots, `nowPlaying` and `queue`. While hosting, a screen at least 840 dp wide (a tablet, or a phone in landscape) shows two columns: now playing as the hero on the left, room code, QR, queue, settings and the end button on the right, each column scrolling on its own. Narrower screens stack the same pieces in one column. Without album art a song shows a static record-label placeholder (`VinylPlaceholderView`). Queue arrows and the drag handle are drawn line icons (`QueueIcons.kt`), not text glyphs; the guest page draws its vote arrows as inline SVG. Guest input borders stay strong on purpose (WCAG 1.4.11 needs 3:1 on control edges); only decorative separators and cards use hairlines.
