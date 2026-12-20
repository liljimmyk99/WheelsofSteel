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
    case "queue_full": return "The queue is full right now.";
    case "invalid_song": return "That song can't be added.";
    default: return "Couldn't add the song. Check your connection and try again.";
  }
}

/** The vote to send when a guest taps up (1) or down (-1): tapping your current vote again takes it back (0). */
export const voteAfterTap = (myVote, tapped) => (myVote === tapped ? 0 : tapped);
