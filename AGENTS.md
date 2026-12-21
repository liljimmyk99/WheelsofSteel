# AGENTS.md

Guidance for AI coding agents working on Jukebox. [SPEC.md](SPEC.md) is the source of truth for requirements; read the relevant section before starting an issue. If code and spec disagree, ask rather than guess.

## What this is

An Android tablet app that acts as a shared party jukebox. The host runs the app; guests join with no app or account by opening a web page served by the tablet over the same Wi-Fi. Guests add songs and vote; the host can add songs from the tablet too and controls playback. It is a real client product, not a demo: favour reliability over cleverness.

## Architecture (assumed; confirm before diverging)

- **Host app:** Android, Kotlin, Jetpack Compose, minSdk 36 (Android 16); no support for older versions, so no compatibility shims.
- **Local server:** an embedded HTTP + WebSocket server (Ktor or NanoHTTPD) in a foreground service. It serves the guest web app and pushes queue/vote/now-playing changes to guests within 2 s.
- **Guest web app:** small static site (plain TypeScript or lightweight framework), bundled into the APK assets. Must work in current Chrome and Safari on phones.
- **Playback:** local files via Media3/ExoPlayer in a background service; YouTube via the official embedded IFrame player in a WebView; songs are added by pasted link, with title and length looked up through the YouTube Data API (no YouTube search; key kept in build config, never committed).
- **State:** the tablet is the single source of truth. Guests are thin clients. No cloud backend.

## Hard rules (from the spec)

- YouTube: official embedded player only, at least 200x200 px, nothing drawn over it. No background or screen-off play, no audio-only, no downloads or caching, no ads sold on YouTube content. Keep the screen awake while hosting; pause YouTube if the host leaves the app.
- Guests give a display name only. No accounts, contacts, location or phone numbers. Session data is deleted 24 h after the session ends. Room codes (4 characters) expire when the session ends.
- Out of scope for v1: guest native apps, paid requests or credits, venue/commercial use, multi-room, chat or profiles. Do not add them.
- Joining, the queue and local songs must work with no internet. YouTube songs are skipped with a notice if the connection drops.
- Accessibility: WCAG 2.2 AA, TalkBack labels on all controls, 48dp touch targets, text scales to 200%.
- Themes only change colors, type and decoration, never layout. Six themes: Modern, Retro 1950s, Neon arcade, Vinyl lounge, Cassette mixtape, Tiki backyard.

## Rules for all agents

These apply to every agent in every harness (Claude, Copilot, Cursor, or any other).

**Scope and honesty**
1. Do only what the issue asks. Put extra ideas in the PR description; don't build them.
2. Say what you did not verify (for example "not run on a device"). Never imply it works if you didn't check.
3. If SPEC.md and an issue disagree, stop and ask. Don't pick one silently.
4. Don't call work done unless the build and tests pass.
5. Items in SPEC.md marked **[Guess]** are unconfirmed. Implement the stated default, keep it easy to change (constant or setting), and note it in the PR.

**Safety**
6. Never commit secrets (YouTube API key, keystores, `local.properties`). Read them from `local.properties` or CI secrets. If you find one in the repo, report it.
7. Don't run destructive commands (`rm -rf`, `git reset --hard`, `git push --force`, deleting data) without asking first.
8. Never push to `main`. Work on a branch and open a PR.
9. Don't merge a PR or close an issue by hand unless the user explicitly gives permission for that PR or issue.

**Code quality**
10. Add a dependency only with a reason stated in the PR. Prefer AndroidX and the standard library.
11. Pure logic (queue order, voting, fair-play limits, skip-by-vote) needs unit tests. A bug fix needs a test that fails first.
12. Match the existing style and structure. Don't reformat files you aren't changing.
13. Don't commit generated files, build output or IDE settings.
14. Run the `unslop` skill/agent on any UI change before committing, if your harness has it; otherwise apply its checks by hand (consistent spacing, colors and type, no generic AI-looking UI).

**Git**
15. Branch names are `issue-<n>-short-slug`. Commit messages are imperative and reference the issue.
16. Keep PRs small: roughly under 400 changed lines. An issue may be split into several PRs; use a GitHub PR stack (each PR based on the previous one) and reference the issue in each.

**Project guardrails**
17. The YouTube rules above are non-negotiable. If a task seems to need breaking one, stop and ask.
18. No data collection. Guests give a display name only, kept for the session. Don't add analytics, tracking or any other collection.
19. Don't build anything on the non-goals list (chat, credits or payments, venue use, guest native apps, multi-room).

**Working with other agents**
20. Before starting an issue, check it isn't assigned and has no open PR. Comment "starting" on it.
21. If you're blocked, comment on the issue with what you tried and stop. Don't guess around it.

**Architecture and code style (host app)**
22. Document code. Every Model, Service and ViewModel gets documentation comments (KDoc), including its static-style functions (companion object or top-level functions). Every helper function in a ViewModel gets a code comment saying what it does and why.
23. Follow MVVM. Organize by screen, and each screen has this layout:
    ```
    /<Screen>
      /Model
      /View
      /ViewModel
    ```
24. Views reuse shared components wherever possible. Check the shared components before writing a new one.
    - Anything used by two or more screens (view components and business logic alike: models, services, helpers) moves to a top-level `/Shared` folder, mirroring the screen layout (`/Shared/View`, `/Shared/Model`, `/Shared/ViewModel`, and `/Shared/Service` for services).
    - When you add a second use of something that lives in one screen, move it to `/Shared` in the same PR and update the imports.
25. Atomize Views. Each screen has a `components` folder holding every component that screen needs, and the same rule applies recursively: a component that is itself built from sub-components gets its own `components` folder.
26. The maintainer is an iOS developer. Mimic Swift and SwiftUI mechanics where Kotlin and Compose allow it: Views are small stateless composables driven by state; a ViewModel exposes observable state (`StateFlow`, like `@Published` on an `ObservableObject`); local UI state uses `remember`/`mutableStateOf` (like `@State`); pass state down and events up (like `@Binding` and closures); name things as Swift would (`fooViewModel`, `FooView`). Prefer readable over clever.
27. Keep a `/docs` directory current. Update it in the same PR whenever you add or change a major feature: what the feature does, which screens and services it touches, and how they talk to each other. Write it so a human who edits the code without an agent can follow it.

## Commands

Needs a JDK 17+ (`JAVA_HOME`; Android Studio's bundled JBR works) and `local.properties` with `sdk.dir`:

```bash
./gradlew assembleDebug      # build
./gradlew test               # unit tests
./gradlew lint               # lint
node --test app/src/test/guest/*.test.mjs   # guest web app tests (Node 22+)
```

## Milestones

Work is tracked in GitHub Milestones M1 to M6 (foundation, queue and guest web, playback, host controls, themes, polish and release). The walking MVP with every Must and Should feature is due the week of Dec 21, 2026.
