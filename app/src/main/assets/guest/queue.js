// Pure helpers for the queue list, free of the DOM so Node can test them.

/** "1st", "2nd", "3rd", "4th", "11th"... */
export function ordinal(n) {
  const rest = n % 100;
  if (rest >= 11 && rest <= 13) return `${n}th`;
  return `${n}${{ 1: "st", 2: "nd", 3: "rd" }[n % 10] ?? "th"}`;
}

/** Rough wait in words: "under a minute", "about 8 min". */
export function formatWait(ms) {
  const minutes = Math.round(ms / 60000);
  return minutes < 1 ? "under a minute" : `about ${minutes} min`;
}

/** The two things the time label can show; tapping it cycles through them. */
export const MODES = ["position", "time"];
export const nextMode = (mode) => MODES[(MODES.indexOf(mode) + 1) % MODES.length];

/** Label for the row at [index] (0-based) with `startsInMs` from the server. */
export function timeLabel(index, startsInMs, mode) {
  if (index === 0) return "Up next";
  return mode === "time" ? `Plays in ${formatWait(startsInMs)}` : `${ordinal(index + 1)} in line`;
}

/** "Mm:ss" for a song length. */
export function formatDuration(ms) {
  const total = Math.round(ms / 1000);
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, "0")}`;
}

/** Friendly text for an error code returned by POST /api/queue. */
export function addErrorMessage(error) {
  switch (error) {
    case "duplicate": return "That song is already in the queue.";
    case "queue_locked": return "The host has locked the queue. You can still vote.";
    case "queue_full": return "The queue is full right now.";
    case "invalid_song": return "That song can't be added.";
    case "explicit": return "The host has turned off explicit songs.";
    case "limit_reached": return "You've reached the host's limit of songs per guest. Wait for one of yours to play.";
    case "muted": return "The host has muted you, so you can't add songs or vote.";
    default: return "Couldn't add the song. Check your connection and try again.";
  }
}

/** True when the host's fair-play [limit] (0 = none) is reached by [count] queued songs. */
export const atLimit = (count, limit) => limit > 0 && count >= limit;

/** "2 of 3 songs queued", plus when a slot frees once the limit is reached; empty when there is no limit. */
export function quotaLabel(count, limit, slotFreesInMs) {
  if (limit <= 0) return "";
  const base = `${count} of ${limit} ${limit === 1 ? "song" : "songs"} queued.`;
  return atLimit(count, limit) && slotFreesInMs != null ? `${base} A slot frees in ${formatWait(slotFreesInMs)}.` : base;
}

/** The vote to send when a guest taps up (1) or down (-1): tapping your current vote again takes it back (0). */
export const voteAfterTap = (myVote, tapped) => (myVote === tapped ? 0 : tapped);

/** True if what the guest typed looks like a web link, so it should be looked up instead of searched. */
export const looksLikeLink = (text) => /^https?:\/\//i.test(text.trim());

/** Friendly text for an error code returned by POST /api/link. */
export function linkErrorMessage(error) {
  switch (error) {
    case "explicit": return "The host has turned off explicit songs.";
    case "invalid_link": return "That doesn't look like a YouTube video link.";
    case "unavailable_video": return "That video can't be added. It may be private, live, or not allowed to play outside YouTube.";
    case "youtube_unavailable": return "YouTube links aren't set up on this tablet. Search for a song on the tablet instead.";
    default: return "Couldn't reach YouTube. Check the connection and try again.";
  }
}
