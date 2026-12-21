import test from "node:test";
import assert from "node:assert/strict";
import { ordinal, formatWait, nextMode, timeLabel, formatDuration, addErrorMessage, voteAfterTap, looksLikeLink, linkErrorMessage, atLimit, quotaLabel } from "../../main/assets/guest/queue.js";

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

test("quotaLabel shows the count, and when a slot frees once at the limit", () => {
  assert.equal(quotaLabel(1, 0, null), "");
  assert.equal(quotaLabel(2, 3, 60000), "2 of 3 songs queued.");
  assert.equal(quotaLabel(3, 3, 8 * 60000), "3 of 3 songs queued. A slot frees in about 8 min.");
  assert.equal(quotaLabel(1, 1, 10000), "1 of 1 song queued. A slot frees in under a minute.");
  assert.equal(quotaLabel(3, 3, null), "3 of 3 songs queued.");
});

test("atLimit needs a limit", () => {
  assert.equal(atLimit(5, 0), false);
  assert.equal(atLimit(2, 3), false);
  assert.equal(atLimit(3, 3), true);
});

test("addErrorMessage explains limit_reached", () => {
  assert.match(addErrorMessage("limit_reached"), /limit/);
});
