# YouTube API Services compliance checklist

Issue #29. Checked against [Required Minimum Functionality](https://developers.google.com/youtube/terms/required-minimum-functionality) and the [Developer Policies](https://developers.google.com/youtube/terms/developer-policies) (as summarised in SPEC.md). This was done by reading the code, not by running the app on a device; "Pass" means the code does it, not that it was observed running. Anything that depends on runtime behaviour is marked Unverified. This is an engineering checklist, not legal review or YouTube's approval.

Files: `YT` = `NowPlaying/View/components/YouTubePlayerView.kt`, `NP` = `NowPlaying/View/NowPlayingView.kt`, `HH` = `HostHome/View/HostHomeView.kt`, `PM` = `Shared/Service/PlaybackManager.kt`, `YR` = `Shared/Service/YouTubeLinkResolver.kt`.

| # | Requirement | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Official embedded IFrame player only | Pass | `YT` loads `https://www.youtube.com/iframe_api` and builds a `YT.Player`; `shouldOverrideUrlLoading` returns true so the page cannot navigate. No other YouTube playback path exists (`PM` only holds state; local songs use Media3). |
| 2 | Player at least 200x200 px | Pass (layout), Unverified (on device) | `YT` applies `widthIn(min = 200.dp).heightIn(min = 200.dp)` and a 16:9 layout that never goes below the min height. dp, so the pixel size is at least 200 on any density. Not measured on the emulator. |
| 3 | Nothing drawn over the player | Pass after fix, Unverified (on device) | `NP` puts title, progress and controls in a `Column` below the player; the notice sits above it, not over it. `PlayerBackgroundView` draws color/photo behind the content. Gap found and fixed: the Retro checkerboard (`ThemeTrim.kt`) was drawn after the content on the whole screen, so a scrolled player could pass under it. Screens now reserve `THEME_TRIM_HEIGHT` at the top (`HH`). Host dialogs (kick confirm) can cover the player while open; this is host UI, not drawn on the video, and is noted as a residual risk. |
| 4 | No background or screen-off play | Pass after fix, Unverified (on device) | `NP` calls `pauseIfYouTube()` on `ON_STOP` (`PM`, unit-tested in `PlaybackManagerTest`). Gap found and fixed: that only changed state, and the JS pause ran in a recomposition effect that may not run while backgrounded. `YT` now also pauses the player directly on `ON_STOP`. Media3/`PlaybackService` is only used for local files. Not observed on a device (home button, screen off). |
| 5 | No audio-only mode | Pass | No code path plays YouTube audio without the visible player; the YouTube source never feeds Media3. |
| 6 | No downloads or caching of YouTube content | Pass (media), note on metadata | `YT` sets `LOAD_NO_CACHE` and never downloads streams. Title/artist/length/thumbnail URL are held in the session queue only and deleted with the session (SPEC: 24 h); `thumbnailUrl` is stored but not displayed or fetched. The WebView/YouTube may keep its own browser storage; not inspected. |
| 7 | No ads sold on YouTube content | Pass | No ad, analytics or tracking dependency in `app/build.gradle.kts` or the manifest. |
| 8 | Screen stays awake while hosting | Pass, Unverified (on device) | `HH` `KeepScreenOn(state.isHosting)` sets `view.keepScreenOn` and clears it on dispose. |
| 9 | Pause YouTube when the host leaves the app | See row 4 | Same mechanism. |
| 10 | Skip with a notice when offline | Pass, Unverified (on device) | `YT` reports `onFailed(offline)` if not validated-online at start, if the player is not ready within 15 s, or when the default network is lost; `PM` skips the song and keeps the host notice. Not tested by turning Wi-Fi off. |
| 11 | API key not committed | Pass | Read from `local.properties` or `YOUTUBE_API_KEY` in `app/build.gradle.kts` (git-ignored). `git grep AIza` finds nothing. The key is compiled into `BuildConfig`, so it is inside the APK; restrict it by package name and SHA-1 in Google Cloud. |
| 12 | Data API used only for title and length | Partial | `YR` makes one `videos.list` call per pasted link (`part=snippet,contentDetails,status`, 1 quota unit). It reads title and duration as required, plus channel name (shown as artist), the age-restricted flag (explicit filter), the embeddable/live checks, and a thumbnail URL that is stored but not used. All are needed for features or are filtering, but go beyond "title and length"; confirm this is acceptable under the API Services terms. No YouTube search is used. |

## Not covered

- The API Services Terms, branding and privacy-policy requirements for the YouTube API compliance audit (a published privacy policy and Terms of Service link are not in this repo).
- Any on-device check. These need a run on the tablet: items 2, 3, 4, 8, 10.
