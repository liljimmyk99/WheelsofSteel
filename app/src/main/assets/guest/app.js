import { timeLabel, nextMode, formatDuration, addErrorMessage } from "./queue.js";
import { normalizeCode, isValidCode, validateName, joinErrorMessage } from "./form.js";

const $ = (id) => document.getElementById(id);
const views = { join: $("join-view"), joined: $("joined-view"), ended: $("ended-view") };
const SAVED = "jukebox-guest"; // sessionStorage: survives a refresh, gone when the tab closes

/** Shows one of the three views and hides the others. */
function show(name) {
  for (const [key, el] of Object.entries(views)) el.hidden = key !== name;
}

let token = null;
let mode = "position"; // what the time label shows; tapping it cycles (see queue.js)
let items = [];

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

/** Redraws the queue list from the last push. */
function renderQueue() {
  $("queue-empty").hidden = items.length > 0;
  $("queue").replaceChildren(...items.map((item, i) => {
    const { song, addedBy } = item.entry;
    const when = document.createElement("button");
    when.type = "button";
    when.className = "when";
    when.textContent = timeLabel(i, item.startsInMs, mode);
    when.setAttribute("aria-label", `${when.textContent}. Tap to switch between position and estimated time.`);
    when.onclick = () => { mode = nextMode(mode); renderQueue(); };
    return row(song, `${song.artist} · ${formatDuration(song.durationMs)} · added by ${addedBy}`, when);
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
  button.disabled = false;
}

let searchTimer;
let searchSeq = 0; // ignore a slow response that arrives after a newer search

/** Searches as the guest types (250 ms after the last key) and lists results with an Add button. */
async function search() {
  const q = $("search").value.trim();
  const seq = ++searchSeq;
  if (!q) { $("results").replaceChildren(); $("search-note").textContent = ""; return; }
  try {
    const response = await fetch(`/api/search?q=${encodeURIComponent(q)}&token=${token}`);
    const body = await response.json();
    if (seq !== searchSeq) return;
    $("search-note").textContent = body.failed ? "Some songs couldn't be searched right now." : body.songs.length ? "" : "No songs found.";
    $("results").replaceChildren(...body.songs.map((song) => {
      const add = document.createElement("button");
      add.type = "button";
      add.textContent = "Add";
      add.setAttribute("aria-label", `Add ${song.title} by ${song.artist}`);
      add.onclick = () => addSong(song, add);
      return row(song, `${song.artist} · ${formatDuration(song.durationMs)}`, add);
    }));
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
    if (update.type === "ended") {
      ended = true;
      sessionStorage.removeItem(SAVED);
      show("ended");
    } else if (update.type === "queue") {
      items = update.items;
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
      body: JSON.stringify({ code, name: $("name").value }),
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
