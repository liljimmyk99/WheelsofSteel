# Themes

The host picks one of six themes (Modern, Retro 1950s, Neon arcade, Vinyl lounge, Cassette mixtape, Tiki backyard). A theme changes only colors, type and decoration, never layout. YouTube always plays in the official player at full size with nothing drawn over it; a theme styles only the frame around it.

## How it flows
1. `ThemePickerView` (HostSettings/View/components) calls `HostSettingsViewModel.setTheme`, which writes `HostSettings.currentTheme` (in memory, like the other switches).
2. The tablet: `HostHomeView` collects the theme and passes it to `JukeboxTheme(theme)` (Shared/View), which maps `ThemeId` to a Material color scheme.
3. The guests: `JukeboxServer` collects `currentTheme` and broadcasts `{"theme":"<wireId>","type":"theme"}` to every connected guest, and sends it once when a guest connects. `assets/guest/app.js` hands it to `theme.js`, which sets `data-theme` on `<html>`; `app.css` has one block of CSS variables per `html[data-theme="..."]`.

## Adding or changing a theme
- Keep `ThemeId.wireId` equal to the `data-theme` name in `app.css` and the list in `theme.js`.
- Fonts are open-licence (OFL) files in `assets/guest/fonts`, used by both sides: the guest CSS `@font-face` and the tablet (`familyOf` in `JukeboxTheme.kt` reads them from assets), so there is one copy and no internet is needed.
- Decoration: Retro draws a checkerboard band on the top edge (tablet `themeTrim()` in `Shared/View/ThemeTrim.kt`, guest `body::before`). It takes no layout space and sits above the content, never over the player.
- Dark themes (Neon arcade, Vinyl lounge) set `ThemeId.isDark`; `MainActivity` then switches the system bar icons to light. Guest CSS uses `--on-accent`, `--field` and `--error` so dark themes keep readable buttons, inputs and errors.
- Tablet looks live in `JukeboxTheme.kt` (`lookFor`); guest looks are the `html[data-theme]` blocks in `app.css`.
- Each look only sets the main colors; `colorSchemeFor` fills in the rest (chips, the switch track, and the `surfaceContainer*` slots that dialogs and menus draw on) from the background, text and primary color, so nothing falls back to Material's default lavender. Dialogs use the plain background: the scrim sets them apart, and a darker tint would push the red text buttons below 4.5:1. `ThemeContrastTest` checks both the contrast and that no container slot keeps a Material default.
- Decoration besides Retro's band is guest CSS only: Neon heading glow, Vinyl and Tiki heading rules, Cassette label-tape heading. The pixel font Neon's spec mentions is not bundled; Orbitron is used throughout.

## Custom player background
The host can replace the background of the now playing section (the player) with a solid color or a photo; "Reset to theme" brings the theme's own back. Guests do not see it: they keep the theme's colors (the SPEC's open question, answered "no" by the maintainer).

- State: `HostSettings.playerBackground` (`PlayerBackground`: Theme, Solid, Image). `JukeboxApp` saves it in SharedPreferences (`host` file) so it returns next session. The photo is copied by `BackgroundImageStore` into the app's private files because the system photo picker only lends access briefly (so no storage permission is needed); a new photo gets a new `version` so the screen reloads it.
- Picking: `BackgroundPickerView` (HostSettings): hue/saturation/brightness sliders (no dependency) and `PickVisualMedia`.
- Drawing: `PlayerBackgroundView` (NowPlaying) draws the color or photo and a dimming layer (`JukeboxConfig.IMAGE_DIM_ALPHA`, a [Guess]) behind the content and switches text and controls to white or black using `Contrast` (WCAG maths, unit-tested to be at least 4.5:1, for photos judged against the brightest possible dimmed pixel). Everything is behind the content, so nothing covers the YouTube player.
