<div align="center">

<img src="docs/images/icon.png" width="140" alt="Wheels of Steel app icon: a neon jukebox">

# Wheels of Steel

**Turn an Android tablet into a party jukebox that everyone in the room controls.**

Guests scan a code, add songs and vote on what plays next.<br>
No app to install, no account, just their phone's browser.

[![CI](https://github.com/liljimmyk99/WheelsofSteel/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/liljimmyk99/WheelsofSteel/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/liljimmyk99/WheelsofSteel)](https://github.com/liljimmyk99/WheelsofSteel/releases/latest)
![Android 16 or later](https://img.shields.io/badge/Android-16%2B-3DDC84?logo=android&logoColor=white)

[Download](https://github.com/liljimmyk99/WheelsofSteel/releases/latest) · [Get started](#get-started) · [Build it](#build-from-source) · [Docs](#documentation)

<img src="docs/images/hero.png" alt="The jukebox in its Neon arcade theme. The tablet shows the playing song, a room code and a QR code; a guest's phone shows the same song, a search box and the queue.">

</div>

## How it works

1. **The host taps Start jukebox.** The tablet shows a 4-character room code and a QR code.
2. **Guests on the same Wi-Fi scan it** and type a name. That's the whole sign-up.
3. **Everyone adds songs and votes.** The queue updates live on every phone, and the tablet plays it.

The tablet does all the work: it plays the music, keeps the queue and serves the guest page itself. There is no cloud server.

## For guests

| Join | Add songs | Vote |
| :---: | :---: | :---: |
| <img src="docs/images/guest-join.png" width="250" alt="Guest join page with a room code and a name field"> | <img src="docs/images/guest-search.png" width="250" alt="Guest search results from the tablet's music, each with an Add button"> | <img src="docs/images/guest-queue.png" width="250" alt="Guest queue with each song's place in line, score, and up and down vote buttons"> |
| Scan the QR code, or type the address and room code | Search or browse the tablet's music, or paste a YouTube link | Vote songs up or down and see when each one will play |

Guests also see what's playing now, can vote to skip it if the host allows that, and can ask to be told when their song is next.

## For the host

<img src="docs/images/host-queue.png" alt="Host screen with the playing song on the left and the queue on the right, ordered by votes">

- **Run the queue:** drag to reorder, play a song next, remove it, or add your own. Play first come, first served, or by votes.
- **Keep it fair:** limit how many songs each guest can queue, and let the room vote to skip.
- **Keep it friendly:** mute or remove a guest, lock the queue or the room, and block explicit songs (best effort).
- **Never go quiet:** when the queue runs out, autoplay shuffles music from the tablet.

<table>
<tr>
<td width="50%"><img src="docs/images/host-guests.png" alt="Guests tab listing six guests, each with Mute and Kick buttons"></td>
<td width="50%"><img src="docs/images/host-settings.png" alt="Settings tab with themes, player background, autoplay, explicit filter and locks"></td>
</tr>
<tr>
<td align="center">See who's here</td>
<td align="center">Set the house rules</td>
</tr>
</table>

### Music from the tablet and YouTube

Music files on the tablet and YouTube videos share one queue. YouTube plays on screen in its official player.

<img src="docs/images/host-youtube.jpg" alt="Host screen playing a YouTube video, with the shared queue beside it">

## Six themes

Pick one in Settings and the tablet and every guest's phone change together. You can also give the tablet's player its own background color or photo.

<img src="docs/images/themes.png" alt="The host screen in all six themes: Modern, Retro 1950s, Neon arcade, Vinyl lounge, Cassette mixtape and Tiki backyard">

## Private, and fine without internet

- **Only a display name.** No accounts, analytics, tracking or ads. Guest names, votes and the queue are kept in memory and wiped when the session ends.
- **Works offline.** Joining, voting and the tablet's own music need only a shared Wi-Fi network or the tablet's hotspot. YouTube songs need internet, and are skipped with a notice if it drops.
- **Room for 50 guests.** In a [5-minute test](docs/load-test.md) with 50 simulated guests on an emulator, new songs reached every guest in under 50 ms. Real Wi-Fi will be slower.

## Get started

You need a tablet with **Android 16 or later**, and Wi-Fi or a hotspot that guests can join.

1. Download the APK from the [latest release](https://github.com/liljimmyk99/WheelsofSteel/releases/latest) and open it on the tablet. Android will ask you to allow installs from that source.
2. Open **Wheels of Steel** and allow access to music, so guests can find the songs on the tablet.
3. Tap **Start jukebox** and pass the code around.

If guests can't open the page, check that they're on the same network as the tablet. Some guest Wi-Fi networks stop devices from reaching each other; the tablet's own hotspot gets around that.

Wheels of Steel is for private parties. It isn't meant for bars, cafes or other venues.

## Build from source

You need JDK 17 or later (the one bundled with Android Studio works) and the Android SDK. Create `local.properties` in the project root:

```properties
sdk.dir=/path/to/Android/sdk
# Optional: a YouTube Data API key. Without one, YouTube links are turned off.
youtube.api.key=YOUR_KEY
```

Git ignores this file. Keep your key out of commits, and don't share an APK built with an unrestricted key: it can be read from the APK.

```bash
./gradlew assembleDebug                      # build
./gradlew test lint                          # unit tests and lint
node --test app/src/test/guest/*.test.mjs    # guest page tests (Node 22+)
```

**Built with** Kotlin, Jetpack Compose, Media3 and an embedded Ktor server. The guest page is plain HTML, CSS and JavaScript with no build step.

## Documentation

| Topic | Read |
| --- | --- |
| How the app fits together | [Architecture](docs/architecture.md), [Server](docs/server.md), [Sessions](docs/sessions.md) |
| Queue and music | [Queue](docs/queue.md), [Playback](docs/playback.md), [Music sources](docs/music-sources.md) |
| Look and feel | [Themes](docs/themes.md), [Guest page](docs/guest-web.md) |
| Accessibility | [Host app](docs/accessibility.md), [Guest page](docs/accessibility-guest.md) |
| Shipping | [Release and signing](docs/release.md), [Load test](docs/load-test.md), [YouTube rules](docs/youtube-compliance.md) |
| Requirements and contributing | [Product spec](SPEC.md), [Working in this repo](AGENTS.md) |

## License

Wheels of Steel is available under the [PolyForm Noncommercial License 1.0.0](LICENSE.md). You can use, change and share it for any noncommercial purpose; commercial use is not covered. The fonts in `app/src/main/assets/guest/fonts` keep their own licenses: Apache 2.0 for Permanent Marker, SIL Open Font License for the rest.

Required Notice: Copyright 2026 Jimmy Kane (https://github.com/liljimmyk99/WheelsofSteel)

---

<sub>Screenshots use made-up songs, artists and guests. The video shown is [Big Buck Bunny](https://peach.blender.org/), © Blender Foundation, [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/).</sub>
