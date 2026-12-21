import { timeLabel, nextMode, formatDuration, addErrorMessage, voteAfterTap, looksLikeLink, linkErrorMessage, atLimit, quotaLabel } from "./queue.js";
import { positionNow, progressLabel, nowPlayingTitle, skipLabel, skipErrorMessage } from "./nowplaying.js";
import { NEXT_NOTIFICATIONS_ENABLED, createNextWatcher, loadOptIn, saveOptIn } from "./notify.js";
import { applyTheme } from "./theme.js";
import { normalizeCode, isValidCode, validateName, joinErrorMessage, deviceId } from "./form.js";

const $ = (id) => document.getElementById(id);
const views = { join: $("join-view"), joined: $("joined-view"), ended: $("ended-view"), kicked: $("kicked-view") };
const SAVED = "jukebox-guest"; // sessionStorage: survives a refresh, gone when the tab closes

/** Shows one of the three views and hides the others. */
function show(name) {
  for (const [key, el] of Object.entries(views)) el.hidden = key !== name;
}

let token = null;
let locked = false; // the host locked the queue: no adding
let full = false; // this guest reached the fair-play limit: no adding
let mode = "position"; // what the time label shows; tapping it cycles (see queue.js)
let items = [];
const watchNext = createNextWatcher();

/** Shows the in-page banner, plus a browser notification only if the guest already allowed them. */
function announceNext(title) {
  const text = `Your song is next: ${title}`;
  $("next-banner").textContent = text;
  $("next-banner").hidden = false;
  if (loadOptIn() && globalThis.Notification?.permission === "granted") new Notification(text);
}

/** Shows the opt-in toggle; permission is requested only when the guest switches it on. */
function setUpNotifyToggle() {
  if (!NEXT_NOTIFICATIONS_ENABLED) return;
  const box = $("notify-next");
  $("notify-row").hidden = false;
  box.checked = loadOptIn() && globalThis.Notification?.permission === "granted";
  box.onchange = async () => {
    const granted = box.checked && globalThis.Notification && (Notification.permission === "granted" || await Notification.requestPermission() === "granted");
    box.checked = Boolean(granted);
    saveOptIn(box.checked);
  };
}
setUpNotifyToggle();

/** Builds a list row: song title/artist in `.info`, plus the given action buttons. */
function row(song, metaText, ...buttons) {
  const li = document.createElement("li");
  const info = document.createElement("span");
  info.className = "info";
  info.textContent = song.title;
  const meta = document.createElement("span");
  meta.className = "meta";
  meta.textContent = metaText;
  info.append(meta);
  li.append(info, ...buttons);
  return li;
}

/** A 1.5-stroke chevron as inline SVG (hidden from screen readers; the button's aria-label names it). */
function chevron(up) {
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  svg.setAttribute("viewBox", "0 0 18 18");
  svg.setAttribute("aria-hidden", "true");
  const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
  path.setAttribute("d", up ? "M4 11 L9 6 L14 11" : "M4 7 L9 12 L14 7");
  svg.append(path);
  return svg;
}

/** One up/down arrow; [mine] is the guest's current vote, so the pressed state is announced. */
function voteButton(entryId, song, mine, direction, verb) {
  const button = document.createElement("button");
  button.type = "button";
  button.append(chevron(direction === 1));
  button.setAttribute("aria-label", `${verb} ${song.title}`);
  button.setAttribute("aria-pressed", String(mine === direction));
  button.onclick = () => sendVote(entryId, voteAfterTap(mine, direction));
  return button;
}

/** Sends a vote; the updated queue (and any reorder) comes back over the WebSocket. */
async function sendVote(entryId, vote) {
  try {
    const response = await fetch("/api/vote", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ token, entryId, vote }) });
    if (response.status === 403) $("search-note").textContent = addErrorMessage((await response.json()).error);
  } catch {
    $("search-note").textContent = "Couldn't send your vote. Check your connection.";
  }
}

let nowPlaying = null; // last push from the tablet, with the time it arrived
let receivedAt = 0;

/** Redraws the now playing card; called on every push and every second while a song plays. */
function renderNowPlaying() {
  if (!nowPlaying) return;
  const song = nowPlaying.song;
  $("now-title").textContent = nowPlayingTitle(nowPlaying);
  $("now-artist").textContent = song ? (nowPlaying.autoplay ? `${song.artist} · Autoplay` : song.artist) : "";
  $("now-progress").hidden = !song;
  if (song && song.durationMs > 0) $("now-progress").value = positionNow(nowPlaying, receivedAt, Date.now()) / song.durationMs;
  $("now-time").textContent = progressLabel(nowPlaying, receivedAt, Date.now());
  const skip = skipLabel(nowPlaying);
  $("skip").hidden = skip === null;
  if (skip !== null) $("skip").textContent = skip;
}

/** Votes to skip the current song, or takes the vote back; the new tally arrives over the WebSocket. */
$("skip").addEventListener("click", async () => {
  try {
    const response = await fetch("/api/skip", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ token, vote: !nowPlaying.iVotedSkip }) });
    $("search-note").textContent = response.ok ? "" : skipErrorMessage((await response.json()).error);
  } catch {
    $("search-note").textContent = skipErrorMessage();
  }
});
setInterval(renderNowPlaying, 1000);

/** Redraws the queue list from the last push. */
function renderQueue() {
  $("queue-empty").hidden = items.length > 0;
  $("queue").replaceChildren(...items.map((item, i) => {
    const { id, song, addedBy } = item.entry;
    const when = document.createElement("button");
    when.type = "button";
    when.className = "when";
    when.textContent = timeLabel(i, item.startsInMs, mode);
    when.setAttribute("aria-label", `${when.textContent}. Tap to switch between position and estimated time.`);
    when.onclick = () => { mode = nextMode(mode); renderQueue(); };
    const votes = document.createElement("span");
    votes.className = "votes";
    const score = document.createElement("span");
    score.className = "score";
    score.textContent = item.score;
    score.setAttribute("role", "img"); // aria-label is only valid on an element with a role
    score.setAttribute("aria-label", `${item.score} votes`);
    votes.append(voteButton(id, song, item.myVote, 1, "Upvote"), score, voteButton(id, song, item.myVote, -1, "Downvote"));
    return row(song, `${song.artist} · ${formatDuration(song.durationMs)} · added by ${addedBy}`, when, votes);
  }));
}

/** Adds a song to the shared queue; the new queue arrives over the WebSocket. */
async function addSong(song, button) {
  button.disabled = true;
  try {
    const response = await fetch("/api/queue", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ token, song }),
    });
    $("search-note").textContent = response.ok ? `Added “${song.title}”.` : addErrorMessage((await response.json()).error);
  } catch {
    $("search-note").textContent = addErrorMessage();
  }
  button.disabled = locked || full;
}

/** Builds the result row with an Add button; shared by search results and the library list. */
function songRow(song) {
  const add = document.createElement("button");
  add.type = "button";
  add.className = "add";
  add.textContent = "Add";
  add.setAttribute("aria-label", `Add ${song.title} by ${song.artist}`);
  add.disabled = locked || full;
  add.onclick = () => addSong(song, add);
  return row(song, `${song.artist} · ${formatDuration(song.durationMs)}`, add);
}

let nextOffset = 0;

/** Loads the next page of the tablet's music library under the Browse button. */
async function browse() {
  try {
    const page = await (await fetch(`/api/library?offset=${nextOffset}&token=${token}`)).json();
    $("library").append(...page.songs.map(songRow));
    nextOffset = page.next ?? 0;
    $("more").hidden = page.next == null;
    $("search-note").textContent = $("library").children.length ? "" : "No songs found on the tablet. The host may need to allow music access.";
  } catch {
    $("search-note").textContent = "Couldn't load the library. Check your connection.";
  }
}
$("browse").addEventListener("click", () => {
  const open = $("library").children.length > 0;
  $("library").replaceChildren();
  $("more").hidden = true;
  nextOffset = 0;
  $("browse").setAttribute("aria-expanded", String(!open));
  if (!open) browse();
});
$("more").addEventListener("click", browse);

let searchTimer;
let searchSeq = 0; // ignore a slow response that arrives after a newer search

/** A pasted YouTube link: the tablet looks the video up and it is listed like a search result, ready to Add. */
async function lookUpLink(url, seq) {
  try {
    const response = await fetch("/api/link", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ token, url }) });
    const body = await response.json();
    if (seq !== searchSeq) return;
    $("results").replaceChildren(...(response.ok ? [songRow(body)] : []));
    $("search-note").textContent = response.ok ? "" : linkErrorMessage(body.error);
  } catch {
    if (seq === searchSeq) $("search-note").textContent = linkErrorMessage();
  }
}

/** Searches as the guest types (250 ms after the last key) and lists results with an Add button. */
async function search() {
  const q = $("search").value.trim();
  const seq = ++searchSeq;
  if (!q) { $("results").replaceChildren(); $("search-note").textContent = ""; return; }
  if (looksLikeLink(q)) return lookUpLink(q, seq);
  try {
    const response = await fetch(`/api/search?q=${encodeURIComponent(q)}&token=${token}`);
    const body = await response.json();
    if (seq !== searchSeq) return;
    $("search-note").textContent = body.failed ? "Some songs couldn't be searched right now." : body.songs.length ? "" : "No songs found.";
    $("results").replaceChildren(...body.songs.map(songRow));
  } catch {
    if (seq === searchSeq) $("search-note").textContent = "Search isn't available. Check your connection.";
  }
}
$("search").addEventListener("input", () => { clearTimeout(searchTimer); searchTimer = setTimeout(search, 250); });
$("search-form").addEventListener("submit", (event) => { event.preventDefault(); clearTimeout(searchTimer); search(); });

/** Opens the live connection; reconnects with the same token until the session ends or the token is rejected. */
function connect(token) {
  const socket = new WebSocket(`${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/ws?token=${token}`);
  let ended = false;
  socket.onmessage = (event) => {
    const update = JSON.parse(event.data);
    if (update.type === "kicked") {
      ended = true; // stop reconnecting
      sessionStorage.removeItem(SAVED);
      show("kicked");
    } else if (update.type === "ended") {
      ended = true;
      sessionStorage.removeItem(SAVED);
      show("ended");
    } else if (update.type === "theme") {
      applyTheme(document.documentElement, update.theme);
    } else if (update.type === "nowplaying") {
      nowPlaying = update;
      receivedAt = Date.now();
      renderNowPlaying();
    } else if (update.type === "queue") {
      items = update.items;
      locked = update.locked === true;
      $("lock-note").hidden = !locked;
      full = atLimit(update.myCount ?? 0, update.limit ?? 0);
      $("quota-note").textContent = quotaLabel(update.myCount ?? 0, update.limit ?? 0, update.slotFreesInMs);
      $("quota-note").hidden = !$("quota-note").textContent;
      if (NEXT_NOTIFICATIONS_ENABLED) {
        if (watchNext(update.mineIsNext)) announceNext(items[0]?.entry.song.title ?? "");
        if (update.mineIsNext !== true) $("next-banner").hidden = true;
      }
      document.querySelectorAll("button.add").forEach((button) => { button.disabled = locked || full; });
      renderQueue();
    } else {
      const n = update.guests;
      $("status").textContent = `${n} ${n === 1 ? "person is" : "people are"} here.`;
    }
  };
  socket.onclose = (event) => {
    if (ended) return;
    if (event.code === 1008) { // token no longer valid
      sessionStorage.removeItem(SAVED);
      show("join");
      return;
    }
    $("status").textContent = "Reconnecting…";
    setTimeout(() => connect(token), 2000);
  };
}

/** Moves to the joined view and starts listening for updates. */
function enter(guestToken, name) {
  token = guestToken;
  $("joined-name").textContent = name;
  show("joined");
  connect(guestToken);
}

/** localStorage, or undefined when the browser blocks it (the device id then lasts one page load). */
function safeStorage() {
  try { return localStorage; } catch { return undefined; }
}

$("join-view").addEventListener("submit", async (event) => {
  event.preventDefault();
  const error = $("error");
  const code = normalizeCode($("code").value);
  const nameProblem = validateName($("name").value);
  if (!isValidCode(code)) { error.textContent = "Enter the 4-character room code shown on the tablet."; $("code").focus(); return; }
  if (nameProblem) { error.textContent = nameProblem; $("name").focus(); return; }
  error.textContent = "";
  try {
    const response = await fetch("/api/join", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ code, name: $("name").value, deviceId: deviceId(safeStorage()) }),
    });
    const body = await response.json();
    if (!response.ok) { error.textContent = joinErrorMessage(body.error); return; }
    sessionStorage.setItem(SAVED, JSON.stringify(body));
    enter(body.token, body.name);
  } catch {
    error.textContent = joinErrorMessage();
  }
});

// Prefill from the QR link (?code=ABCD) and resume after a refresh.
$("code").value = normalizeCode(new URLSearchParams(location.search).get("code") ?? "");
const saved = JSON.parse(sessionStorage.getItem(SAVED) ?? "null");
if (saved) enter(saved.token, saved.name);
else if ($("code").value) $("name").focus();
