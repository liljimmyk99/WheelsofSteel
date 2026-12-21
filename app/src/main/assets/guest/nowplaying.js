// Pure helpers for the now playing card, free of the DOM so Node can test them.
import { formatDuration } from "./queue.js";

/** Where the song is now: the position the tablet sent, plus the time since it arrived while playing, capped at the song length. */
export function positionNow(update, receivedAt, now) {
  if (!update.song) return 0;
  const elapsed = update.isPlaying ? now - receivedAt : 0;
  return Math.min(update.song.durationMs, Math.max(0, update.positionMs + elapsed));
}

/** "1:05 / 3:20" for the progress line. */
export function progressLabel(update, receivedAt, now) {
  return update.song ? `${formatDuration(positionNow(update, receivedAt, now))} / ${formatDuration(update.song.durationMs)}` : "";
}

/** The heading line: the song, or a hint when nothing plays. */
export function nowPlayingTitle(update) {
  if (!update.song) return "Nothing playing yet";
  return `${update.isPlaying ? "Now playing" : "Paused"}: ${update.song.title}`;
}
