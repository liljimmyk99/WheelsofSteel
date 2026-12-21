import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { THEMES } from "../../main/assets/guest/theme.js";

const css = readFileSync(new URL("../../main/assets/guest/app.css", import.meta.url), "utf8");

/** Variables of a theme: the :root defaults overridden by its html[data-theme] block. */
function vars(theme) {
  const read = (selector) => {
    const body = css.match(new RegExp(`${selector.replace(/[[\]"]/g, "\\$&")}\\s*\\{([^}]*)\\}`))?.[1] ?? "";
    return Object.fromEntries([...body.matchAll(/--([\w-]+):\s*(#[0-9a-f]{6})\b/gi)].map((m) => [m[1], m[2]]));
  };
  return { ...read(":root"), ...(theme === "modern" ? {} : read(`html[data-theme="${theme}"]`)) };
}

const luminance = (hex) => {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255)
    .map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
};
const ratio = (a, b) => {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
};

for (const theme of THEMES) {
  test(`${theme}: text is 4.5:1 and UI edges are 3:1 (WCAG 1.4.3, 1.4.11)`, () => {
    const v = vars(theme);
    const checks = [
      ["ink on paper", v.ink, v.paper, 4.5],
      ["ink on field", v.ink, v.field, 4.5],
      ["on-accent on accent", v["on-accent"], v.accent, 4.5],
      ["error on paper", v.error, v.paper, 4.5],
      ["line on paper", v.line, v.paper, 3],
      ["line on field", v.line, v.field, 3],
    ];
    for (const [name, fg, bg, min] of checks) {
      assert.ok(fg && bg, `${theme}: ${name} has a color`);
      assert.ok(ratio(fg, bg) >= min, `${theme}: ${name} is ${ratio(fg, bg).toFixed(2)}, needs ${min}`);
    }
  });
}
