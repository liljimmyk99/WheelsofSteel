// Pure helpers for the join form, kept free of the DOM so they can be unit-tested with Node.
// Keep these constants in step with RoomCodeGenerator and JukeboxConfig in the Android app.
export const CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
export const CODE_LENGTH = 4;
export const MAX_NAME_LENGTH = 30;

/** Upper-cases and trims what the guest typed. */
export function normalizeCode(input) {
  return input.trim().toUpperCase();
}

/** True for a 4-character code made only of room-code characters. */
export function isValidCode(code) {
  return code.length === CODE_LENGTH && [...code].every((c) => CODE_ALPHABET.includes(c));
}

/** Returns an error message for a bad display name, or null if it is fine. */
export function validateName(input) {
  const name = input.trim();
  if (name.length === 0) return "Enter a name so friends can see who added each song.";
  if (name.length > MAX_NAME_LENGTH) return `Use ${MAX_NAME_LENGTH} characters or fewer.`;
  return null;
}

/** Friendly text for an error code returned by POST /api/join. */
export function joinErrorMessage(error) {
  switch (error) {
    case "wrong_code": return "That room code doesn't match. Check the code on the tablet.";
    case "no_session": return "This jukebox session has ended.";
    case "invalid_name": return "That name can't be used. Try a different one.";
    case "full": return "This jukebox is full.";
    default: return "Couldn't reach the jukebox. Check you are on the same Wi-Fi.";
  }
}
