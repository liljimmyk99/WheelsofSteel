import test from "node:test";
import assert from "node:assert/strict";
import { positionNow, progressLabel, nowPlayingTitle } from "../../main/assets/guest/nowplaying.js";

const song = { title: "Hey", artist: "Band", durationMs: 200000 };

test("position counts on while playing, and stays put when paused", () => {
  assert.equal(positionNow({ song, isPlaying: true, positionMs: 10000 }, 1000, 6000), 15000);
  assert.equal(positionNow({ song, isPlaying: false, positionMs: 10000 }, 1000, 6000), 10000);
});

test("position never passes the song length", () => {
  assert.equal(positionNow({ song, isPlaying: true, positionMs: 199000 }, 0, 60000), 200000);
});

test("nothing playing", () => {
  const idle = { song: null, isPlaying: false, positionMs: 0 };
  assert.equal(positionNow(idle, 0, 5000), 0);
  assert.equal(progressLabel(idle, 0, 0), "");
  assert.equal(nowPlayingTitle(idle), "Nothing playing yet");
});

test("labels", () => {
  assert.equal(progressLabel({ song, isPlaying: true, positionMs: 65000 }, 0, 0), "1:05 / 3:20");
  assert.equal(nowPlayingTitle({ song, isPlaying: false, positionMs: 0 }), "Paused: Hey");
});
