import test from "node:test";
import assert from "node:assert/strict";
import { THEMES, themeOrDefault, applyTheme } from "../../main/assets/guest/theme.js";

test("all six themes are known and unknown names fall back to modern", () => {
  assert.equal(THEMES.length, 6);
  assert.equal(themeOrDefault("neon"), "neon");
  assert.equal(themeOrDefault("<script>"), "modern");
  assert.equal(themeOrDefault(undefined), "modern");
});

test("applyTheme sets data-theme", () => {
  const root = { dataset: {} };
  applyTheme(root, "tiki");
  assert.equal(root.dataset.theme, "tiki");
  applyTheme(root, "bogus");
  assert.equal(root.dataset.theme, "modern");
});
