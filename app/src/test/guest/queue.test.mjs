import test from "node:test";
import assert from "node:assert/strict";
import { ordinal, formatWait, nextMode, timeLabel, formatDuration, addErrorMessage, voteAfterTap, looksLikeLink, linkErrorMessage } from "../../main/assets/guest/queue.js";

test("ordinal handles teens and endings", () => {
  assert.deepEqual([1, 2, 3, 4, 11, 12, 13, 21, 22].map(ordinal), ["1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd"]);
});

test("formatWait rounds to minutes", () => {
  assert.equal(formatWait(20000), "under a minute");
  assert.equal(formatWait(8 * 60000 + 10000), "about 8 min");
});

test("mode cycles between position and time", () => {
  assert.equal(nextMode("position"), "time");
  assert.equal(nextMode("time"), "position");
});

test("timeLabel shows position or estimate, first is always up next", () => {
  assert.equal(timeLabel(0, 0, "time"), "Up next");
  assert.equal(timeLabel(2, 480000, "position"), "3rd in line");
  assert.equal(timeLabel(2, 480000, "time"), "Plays in about 8 min");
});

test("formatDuration and error messages", () => {
  assert.equal(formatDuration(185000), "3:05");
  assert.match(addErrorMessage("duplicate"), /already/);
  assert.match(addErrorMessage(undefined), /Couldn't add/);
  assert.match(addErrorMessage("explicit"), /explicit/);
  assert.match(linkErrorMessage("explicit"), /explicit/);
  assert.match(addErrorMessage("queue_locked"), /locked/);
  assert.match(addErrorMessage("muted"), /muted/);
});

test("tapping the same arrow again removes the vote, the other arrow switches it", () => {
  assert.equal(voteAfterTap(0, 1), 1);
  assert.equal(voteAfterTap(1, 1), 0);
  assert.equal(voteAfterTap(1, -1), -1);
  assert.equal(voteAfterTap(-1, -1), 0);
});

test("only web links are looked up, everything else is searched", () => {
  assert.equal(looksLikeLink(" https://youtu.be/dQw4w9WgXcQ "), true);
  assert.equal(looksLikeLink("youtube rick"), false);
  assert.match(linkErrorMessage("invalid_link"), /YouTube video link/);
});
