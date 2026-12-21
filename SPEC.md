# Android Jukebox app: product requirements (v0.1)

Dec 18, 2026 · @JImmy

## Overview

Jukebox is an Android app that turns one Android tablet into a shared music player: a host starts a session, and people on the same Wi-Fi add songs to a common queue and vote on what plays next.

This is a first draft built mostly on guesses. Every statement marked **\[Guess\]** is an assumption that needs JImmy’s confirmation before design or build work depends on it. Open questions are collected at the end.

- **\[Guess\]** The core idea is a social, party-style jukebox (many people, one speaker), not a personal music player with a retro jukebox look.
- **Decided:** music comes from two sources, YouTube (including music videos) and audio files stored on the host tablet. This is a real product for a client that will be used day to day, not a demo or portfolio piece, so v1 must be reliable enough for real parties.

## Music sources

V1 plays from YouTube and from the host phone’s own music files, and the two behave very differently: YouTube must play on screen, local files can play in the background.

|  | YouTube | Host tablet files |
| --- | --- | --- |
| What guests can pick | Any YouTube video that can play in the embedded player, added by pasting its link (no YouTube search); the app looks up the title and length through the YouTube Data API | Every song in the host’s on-device library (MP3, AAC, FLAC, etc.), browsable and searchable by guests (client requirement) |
| How it plays | In the official YouTube embedded player, visible on the host screen, at least 200 x 200 px, nothing drawn over it ([Required Minimum Functionality](https://developers.google.com/youtube/terms/required-minimum-functionality)) | Android media player with a background service and lock screen controls |
| Background or screen-off play | Not allowed, and accepted for v1 (confirmed): the policies ban playing from a background player and separating audio from video ([Developer Policies](https://developers.google.com/youtube/terms/developer-policies), III.I.7 to 9) | Allowed |
| Downloads or caching | Not allowed (III.E.1.a) | Not needed |
| Accounts | No guest accounts, but every guest must enter a display name, shown on each song they add; API key on our side | None; the host grants music-file access on first launch (Read media audio permission), which also lets guests browse the library |
| Main risk | Policy review by YouTube; a link only works if the video allows embedding | Small library; only the host’s own songs |

**YouTube Music:** it has no public playback or search API as far as I can find, so v1 accepts regular YouTube links, which cover most official music videos and “topic” audio tracks. Guests find the song on YouTube themselves and paste the link; the app does not search YouTube **(confirmed)**.

**Mixing sources:** one queue holds songs from both sources. When a YouTube song is up, the host screen switches to the video player; when a local song is up, the now playing screen shows album art. **\[Guess\]**

Policy text checked on 2026-12-18.

## Goals and non-goals

A walking MVP with every v1 feature is due the week of Dec 21, 2026, built with AI coding agents. The v1 goal is that a group can go from “someone opens the app” to “everyone is adding songs” in under 60 seconds **\[Guess\]**.

**Goals**

1. Let a host start a jukebox session on one Android tablet that plays through its speaker, headphones or a Bluetooth speaker.
2. Let guests join fast, with no account, by scanning a QR code or typing a short room code. Guests must be on the same Wi-Fi network as the host tablet, which runs a small web server that their browser connects to **(confirmed)**.
3. Let guests add songs and upvote or downvote queued songs, so the queue reflects the room.
4. Give the host final control: skip, remove, reorder, pause, and kick or mute a guest.
5. Feel like a jukebox: a bold, playful “now playing” screen that looks good on a phone left on a table **(confirmed)**.

**Non-goals for v1**

- A guest app on iOS or Android. Guests on any phone use the website served by the host tablet; only the host runs the Android app **(confirmed)**.
- Hosting or selling music. The app only plays from an existing source.
- Paid song requests, coins or credits of any kind. These will never be part of the project **(confirmed)**.
- Venue or commercial use, such as bars and cafes. This is never a use case **(confirmed)**. Multi-room playback across several speakers is also out.
- Social profiles, followers or chat.

## Target users

The app serves two roles in every session, a host and guests, and the primary setting is a house party of 5 to 30 people **\[Guess\]**.

| Persona | Role | Context | What they need most |
| --- | --- | --- | --- |
| Maya, 27, party host | Host | Hosts friends at home a few times a month; owns a Bluetooth speaker | Music that keeps going without her babysitting the phone; power to veto bad picks |
| Dev, 31, guest | Guest | Arrives mid-party, doesn’t want to install anything | Add a song in under 30 seconds from his own phone; see when it will play |
| Sam, 22, road-tripper | Host and guest | Car rides with 3 to 4 friends; phone on the car’s Bluetooth | Fair turns so one person doesn’t hog the aux |

**\[Guess\]** Every persona above is invented. Real interviews with 5 or so hosts would confirm which party settings (home, car, outdoors) matter most.

## Core features

V1 needs eight must-have features; priorities are a first guess for JImmy to reorder.

| Feature | What it does | Priority |
| --- | --- | --- |
| Host a session | Host taps “Start jukebox”, gets a room code and QR code, connects the music source | Must (v1) |
| Join a session | Guest scans the QR or enters the code; joins on the tablet’s website with a required display name | Must (v1) |
| Search and add songs | Guest searches the music source and adds a song to the shared queue | Must (v1) |
| Shared queue | Everyone sees the live queue, who added each song, and its estimated play time | Must (v1) |
| Voting | Upvote or downvote queued songs. The host picks the queue order **(confirmed)**: first-come order (default), or by votes with ties broken by time added. The host can also drag songs into any order at any time. | Must (v1) |
| Now playing screen | Big album art, title, artist, progress, next 3 songs, room code on screen | Must (v1) |
| Host controls | Skip, remove, pin to next, pause, kick a guest, lock the queue | Must (v1) |
| Fair-play limits | Max songs per guest in the queue. The host turns the limit on or off and sets the number of songs **(confirmed)**; default 3 when on **\[Guess\]** | Should (v1) |
| Autoplay when queue empties | Plays from a host-chosen playlist or similar songs so music never stops | Must (v1) |
| Explicit content filter | Host toggle to block explicit tracks | Must (v1) |
| Skip by vote | Host turns vote-to-skip on or off (confirmed). When on, a song skips once the share of guests the host sets (confirmed; default 50%) vote to skip **\[Guess\]** | Should (v1) |
| Session history | List of everything played, savable as a playlist | Later |
| Jukebox themes | Host picks the look from six themes (see Themes and player background) and can set the player background to any color or picture (confirmed); applies to the tablet and the guest website | Should (v1) |

## Themes and player background

The host picks one of six themes, and can also replace the player’s background with any color or picture they like. Every screen is drawn on the [design canvas](https://claude.ai/artifact/Ew9c2KoA6EYmtdWCm8Fd7j).

| Theme | Look | Designed so far |
| --- | --- | --- |
| Modern | Warm off-white, near-black text, one coral accent; Space Grotesk and Inter | Full set: host now playing, YouTube, settings, library, queue; guest join, queue, add a song |
| Retro 1950s | Cream and cherry red, teal jukebox arch, checkerboard trim; Lobster script and Oswald caps | Host now playing and YouTube; guest queue and add a song |
| Neon arcade | Dark navy with glowing cyan and pink; Orbitron and pixel-font labels | Host now playing and YouTube; guest queue and add a song |
| Vinyl lounge | Midnight navy with brass accents; DM Serif Display and DM Sans | Theme idea: host now playing only |
| Cassette mixtape | Paper off-white and charcoal with a tape-label yellow; Permanent Marker and Space Mono | Theme idea: host now playing only |
| Tiki backyard | Deep teal and warm orange on cream; Lilita One and Nunito | Theme idea: host now playing only |

**Theme rules**

- The theme applies to the tablet and every guest’s phone at once, and the host can change it at any time during a session.
- Every theme uses the same layouts; only colors, type and decoration change.
- YouTube songs always play in the official YouTube player at full size, with nothing drawn over it. A theme only styles the frame around the player and the controls below it.

**Custom player background (confirmed)**

- The host can set the background of the player (the now playing screen) to anything they like, not only the colors of the six themes.
- Options: any solid color from a full color picker, or a picture chosen from the tablet’s photos **\[Guess\]**.
- The rest of the theme (fonts, buttons, accents) stays the same; only the background changes.
- Text and controls on top must stay readable: the app switches between light and dark text and adds a dimming layer over busy pictures so contrast stays at or above 4.5:1 **\[Guess\]**.
- A “Reset to theme” button brings back the theme’s own background.
- The custom background is saved on the tablet and used again in the next session **\[Guess\]**.
- Open question: should guests’ phones show the custom background too, or keep the theme’s colors?

## User stories

Ten stories cover the v1 must-haves; each lists the checks that prove it works.

**Host**

1. As a host, I want to start a jukebox in one tap so the party isn’t waiting on me.
   - Session starts and shows a 4-character room code and QR code within 3 seconds.
   - Host connects the music source once; later sessions reuse it.
2. As a host, I want to skip or remove any song so one bad pick doesn’t ruin the mood.
   - Skip takes effect in under 1 second; removal disappears from every guest’s queue within 2 seconds.
3. As a host, I want to remove a guest who is spamming the queue.
   - Kicked guest’s queued songs are removed and they cannot rejoin that session with the same device **\[Guess\]**.
4. As a host, I want music to keep playing when the queue runs out.
   - When the last song ends, autoplay starts within 2 seconds from the host’s fallback playlist.
5. As a host, I want to leave the app or lock my phone without the music stopping.
   - Local songs keep playing in the background with notification and lock screen controls. YouTube songs need the app on screen, so the app keeps the screen awake while hosting and pauses YouTube if the host leaves the app.

**Guest**

6. As a guest, I want to join without installing an app or creating an account.
   - Scanning the QR opens a web page; a display name is required (no account) and puts me in the session in under 30 seconds. My name shows on every song I add.
7. As a guest, I want to search for a song and add it to the queue.
   - Results from the tablet’s music appear as I type, and I can paste a YouTube link to add that video; adding shows the song in the queue with my name and an estimated play time.
   - If I’m at my song limit, I see how many songs I have queued and when a slot frees up.
8. As a guest, I want to upvote songs I like so the room’s favorites play sooner.
   - One vote per guest per song; I can change or remove my vote. When the host has vote ordering on, the queue reorders live.
9. As a guest, I want to see what’s playing and what’s next from my own phone.
   - Guest view mirrors the now playing screen, updating within 2 seconds of a change.
10. As a guest, I want to know when my song is coming up so I don’t miss it.
    - **\[Guess\]** Optional notification when my song is next.

## Non-functional requirements

The hardest constraints are uninterrupted playback and near-instant queue sync; every target below is a **\[Guess\]** to validate.

| Area | Requirement |
| --- | --- |
| Platform | Host app on Android tablets, minimum Android 16 (API 36) (confirmed); older versions are not supported. Google’s AndroidX libraries need no compatibility fallbacks for older versions. The tablet runs a local web server; guests open its page in current Chrome or Safari on the same Wi-Fi |
| Playback reliability | No audio gaps over 1 second between local songs (YouTube songs may need up to 3 seconds to load); local playback survives screen lock, app switching and Doze for a 4-hour session |
| Sync latency | Queue and vote changes reach all guests within 2 seconds over the shared local Wi-Fi |
| Scale | Tablet’s local server handles up to 50 connected guests per session in v1 |
| Performance | Host app cold start under 2 seconds on a mid-range phone; search results under 1 second |
| Battery | Hosting 4 hours of local music uses under 30% battery with the screen off. YouTube needs the screen on, so the app should warn the host to plug in |
| Offline and network | Guests reach the tablet over local Wi-Fi, so joining, the queue and local songs keep working without internet. YouTube songs need internet and are skipped with a notice if it drops. With no Wi-Fi around (a car trip, outdoors), the host can turn on a hotspot from the tablet and guests join that network (confirmed); the app guides the host through the system hotspot setting where it can’t start one itself |
| Privacy | Guests give only a display name; no contacts, location or phone numbers collected; session data deleted 24 hours after it ends |
| Security | Room codes expire when the session ends; host can lock the room to stop new joins |
| Accessibility | Meets WCAG 2.2 AA: TalkBack labels on all controls, 48dp touch targets, text scales to 200% |
| Licensing and terms | Must pass YouTube API compliance: official player only, no background or audio-only play, no downloads, no ads sold on YouTube content. |

## Open questions

One question is open: whether guests’ phones show the host’s custom player background (see Themes and player background). The last answered question is recorded below.

- [ ] A walking MVP is due the week of Dec 21, 2026, and it includes every v1 feature (Must and Should) in Core features, built with AI coding agents (confirmed).
