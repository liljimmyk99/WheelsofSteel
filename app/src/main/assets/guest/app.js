import { normalizeCode, isValidCode, validateName, joinErrorMessage } from "./form.js";

const $ = (id) => document.getElementById(id);
const views = { join: $("join-view"), joined: $("joined-view"), ended: $("ended-view") };
const SAVED = "jukebox-guest"; // sessionStorage: survives a refresh, gone when the tab closes

/** Shows one of the three views and hides the others. */
function show(name) {
  for (const [key, el] of Object.entries(views)) el.hidden = key !== name;
}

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
function enter(token, name) {
  $("joined-name").textContent = name;
  show("joined");
  connect(token);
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
