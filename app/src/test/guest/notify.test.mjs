import test from "node:test";
import assert from "node:assert/strict";
import { createNextWatcher, loadOptIn, saveOptIn } from "../../main/assets/guest/notify.js";

test("fires once per false-to-true flip, not on first load or repeated pushes", () => {
  const watch = createNextWatcher();
  assert.equal(watch(true), false); // first push, already next
  assert.equal(watch(true), false);
  assert.equal(watch(false), false);
  assert.equal(watch(true), true);
  assert.equal(watch(true), false);
  assert.equal(watch(false), false);
  assert.equal(watch(true), true);
});

test("first push false then true fires; missing flag counts as false", () => {
  const watch = createNextWatcher();
  assert.equal(watch(undefined), false);
  assert.equal(watch(true), true);
});

test("opt-in is off by default, saved, and survives broken storage", () => {
  const data = {};
  const storage = { getItem: (k) => data[k] ?? null, setItem: (k, v) => { data[k] = v; } };
  assert.equal(loadOptIn(storage), false);
  saveOptIn(true, storage);
  assert.equal(loadOptIn(storage), true);
  const broken = { getItem() { throw new Error("denied"); }, setItem() { throw new Error("denied"); } };
  assert.equal(loadOptIn(broken), false);
  saveOptIn(true, broken);
});
