# Accessibility (host app)

Target: WCAG 2.2 AA (issue #27). The guest page is covered in `accessibility-guest.md`.

- **Labels.** Every icon, canvas and control has a TalkBack label: QR code (`QrCodeView`), queue chevrons and drag handle (`QueueRowView`), playback buttons, hue/saturation/brightness sliders. Purely decorative drawing (`VinylPlaceholderView`, the color preview swatch) is hidden from TalkBack.
- **Switches.** `SwitchRowView` and the order-by-votes row use `toggleable(role = Switch)` on the whole row, so TalkBack reads the label together with on/off and the whole row is the touch target. The inner `Switch` has `onCheckedChange = null`.
- **Touch targets.** Every clickable is at least 48 dp. Use `heightIn`/`sizeIn(min = ...)`, never a fixed size, so text can grow.
- **Text scale.** Text is in sp, no fixed heights around text, and the host screens scroll, so 200% text does not clip.
- **Contrast.** `ThemeContrastTest` checks all six themes through `colorSchemeFor()`: 4.5:1 for body text, help text, button text (filled, outlined and text buttons) and chips; 3:1 for outlines. Cassette's primary is a dark mustard (the old tape yellow was 1.45:1 as button text) and Tiki's orange is slightly darker. Change a theme color and the test tells you if it broke AA.
- **YouTube.** The embedded player stays untouched (no overlays), per the spec.

Not covered by tests: TalkBack reading order and focus on a real device.
