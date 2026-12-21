// Theme names the guest page knows; must match ThemeId.wireId on the tablet and the data-theme blocks in app.css.
export const THEMES = ["modern", "retro", "neon", "vinyl", "cassette", "tiki"];

/** The theme to show for [name]: the name itself when known, otherwise Modern. */
export function themeOrDefault(name) {
  return THEMES.includes(name) ? name : "modern";
}

/** Switches the page look by setting `data-theme` on [root] (the <html> element). */
export function applyTheme(root, name) {
  root.dataset.theme = themeOrDefault(name);
}
