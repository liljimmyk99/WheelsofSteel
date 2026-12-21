# Guest web app accessibility (WCAG 2.2 AA)

Files: `app/src/main/assets/guest/` (`index.html`, `app.css`, `app.js`). Host-app (Compose) accessibility is in `docs/accessibility.md`.

## What is in place
- **Names and labels:** every input has a visible `<label>`; the code and name fields point at `#error` with `aria-describedby`. Icon-only vote buttons get `aria-label="Upvote <title>"` / `"Downvote <title>"` and `aria-pressed`. Add buttons say `Add <title> by <artist>`. The vote score is `role="img"` with `aria-label="N votes"`. Song lists have `aria-label`s.
- **Live regions:** `#error` (`role="alert"`), `#status`, `#now-title`, `#next-banner`, `#search-note`, `#queue-empty` and `#queue` use `aria-live="polite"`.
- **Focus:** `:focus-visible` draws a 3px outline (ink color; accent on the dark Neon and Vinyl themes).
- **Touch targets:** inputs 3.25rem, buttons 3rem to 3.5rem (48px or more at default size, and they grow with text).
- **Zoom:** all sizes are rem, rows wrap (`flex-wrap`), long titles use `overflow-wrap: anywhere`, the room code letter spacing is narrow enough for 4 characters at 200%.
- **Motion:** nothing animates; a `prefers-reduced-motion` rule disables animation, transitions and smooth scroll as a guard for future changes.
- **Contrast:** `app/src/test/guest/contrast.test.mjs` reads the color variables from `app.css` for each theme in `theme.js` and checks text pairs at 4.5:1 and control edges at 3:1. Progress bars and the next-song banner use `--line` (not `--accent`) because Cassette's yellow accent is only 1.45:1 on its paper.

## Not verified
Real screen readers (TalkBack, VoiceOver), real 200% browser zoom, and `hairline` decorative borders (exempt, not tested).
