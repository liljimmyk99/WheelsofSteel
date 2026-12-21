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
- Themes with no look of their own yet fall back to Modern (tablet: `colorsFor` in `JukeboxTheme.kt`; guest: the `:root` variables).
