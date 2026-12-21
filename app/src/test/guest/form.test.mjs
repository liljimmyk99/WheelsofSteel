import test from "node:test";
import assert from "node:assert/strict";
import { normalizeCode, isValidCode, validateName, joinErrorMessage, deviceId, KICKED_MESSAGE } from "../../main/assets/guest/form.js";

test("normalizeCode trims and upper-cases", () => assert.equal(normalizeCode(" ab3k "), "AB3K"));

test("isValidCode accepts only 4 room-code characters", () => {
  assert.ok(isValidCode("AB3K"));
  assert.ok(!isValidCode("AB3"));
  assert.ok(!isValidCode("AB3KK"));
  assert.ok(!isValidCode("AB0K")); // 0 is not in the alphabet
  assert.ok(!isValidCode("ab3k")); // must be normalised first
});

test("validateName requires a trimmed name of at most 30 characters", () => {
  assert.ok(validateName("   "));
  assert.ok(validateName("x".repeat(31)));
  assert.equal(validateName("  Dev "), null);
  assert.equal(validateName("x".repeat(30)), null);
});

test("joinErrorMessage maps server errors and falls back to a network message", () => {
  assert.match(joinErrorMessage("wrong_code"), /doesn't match/);
  assert.match(joinErrorMessage("no_session"), /ended/);
  assert.match(joinErrorMessage(undefined), /Wi-Fi/);
});

test("join errors for a locked room and a kick", () => {
  assert.match(joinErrorMessage("room_locked"), /locked/);
  assert.equal(joinErrorMessage("kicked"), KICKED_MESSAGE);
});

test("deviceId is created once, kept in storage, and survives blocked storage", () => {
  const data = {};
  const storage = { getItem: (k) => data[k] ?? null, setItem: (k, v) => { data[k] = v; } };
  const first = deviceId(storage);
  assert.match(first, /^[0-9a-f]{32}$/);
  assert.equal(deviceId(storage), first);
  const blocked = { getItem() { throw new Error("denied"); }, setItem() { throw new Error("denied"); } };
  assert.match(deviceId(blocked), /^[0-9a-f]{32}$/);
  assert.match(deviceId(undefined), /^[0-9a-f]{32}$/);
});
