// "Your song is next" notice: transition detection and opt-in, free of the DOM so Node can test it.

/** Set to false to turn the feature off for every guest. [Guess] optional per the spec. */
export const NEXT_NOTIFICATIONS_ENABLED = true;
const KEY = "jukebox-notify-next";

/** Remembers each push's `mineIsNext` and reports true only when it flips from false to true (never on the first push). */
export function createNextWatcher() {
  let previous = null;
  return (mineIsNext) => {
    const fired = previous === false && mineIsNext === true;
    previous = mineIsNext === true;
    return fired;
  };
}

/** The guest's saved opt-in; false if storage is unavailable. */
export function loadOptIn(storage = globalThis.localStorage) {
  try { return storage.getItem(KEY) === "1"; } catch { return false; }
}

/** Saves the opt-in; silently ignored if storage is unavailable. */
export function saveOptIn(on, storage = globalThis.localStorage) {
  try { storage.setItem(KEY, on ? "1" : "0"); } catch { /* private mode: lasts until reload */ }
}
