// Load check: N guests hold a WebSocket for DURATION seconds while adding songs and voting.
// Usage: node scripts/load/load.mjs <roomCode> [host=localhost:8080] [guests=50] [seconds=300]
// Sync latency = time from a probe guest's POST /api/queue to the matching queue frame arriving at every other guest.
const [code, host = 'localhost:8080', n = '50', secs = '300'] = process.argv.slice(2);
if (!code) { console.error('usage: load.mjs <roomCode> [host] [guests] [seconds]'); process.exit(2); }
const N = +n, DURATION = +secs * 1000;
const api = (p, body) => fetch(`http://${host}${p}`, { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(body) });
const stats = { joined: 0, drops: 0, frames: 0, addOk: 0, addRejected: 0, votes: 0, errors: 0 };
const pending = new Map(); // sourceId -> { sentAt, seen:Set }
const latencies = [];
const guests = [];
let stopping = false;

function connect(g) {
  const ws = new WebSocket(`ws://${host}/ws?token=${g.token}`);
  g.ws = ws;
  ws.onmessage = (e) => {
    stats.frames++;
    if (e.data.includes('"items"')) { try { g.ids = JSON.parse(e.data).items.map((x) => x.entry.id); } catch {} }
    for (const [id, p] of pending) if (e.data.includes(id) && !p.seen.has(g.i)) {
      p.seen.add(g.i);
      latencies.push(Date.now() - p.sentAt);
      if (p.seen.size >= guests.length - 1) pending.delete(id);
    }
  };
  ws.onclose = () => { if (!stopping) { stats.drops++; setTimeout(() => connect(g), 500 + Math.random() * 1000); } };
  ws.onerror = () => {};
}
const song = (id) => ({ source: 'LOCAL', sourceId: id, title: `Load ${id}`, artist: 'Load', durationMs: 180000 });

for (let i = 0; i < N; i++) {
  const r = await api('/api/join', { code, name: `Guest ${i}`, deviceId: `load-${i}` });
  if (!r.ok) { console.error('join failed', i, r.status, await r.text()); stats.errors++; continue; }
  const { token } = await r.json();
  const g = { i, token, songs: 0 }; guests.push(g); stats.joined++;
  connect(g);
}
console.log(`joined ${stats.joined}/${N}`);

const t0 = Date.now(); let seq = 0;
const timer = setInterval(async () => {
  const g = guests[Math.floor(Math.random() * guests.length)];
  try {
    if (Math.random() < 0.5) {
      const r = await api('/api/queue', { token: g.token, song: song(`s${seq++}`) });
      r.ok ? stats.addOk++ : stats.addRejected++;
    } else {
      const id = g.ids?.[Math.floor(Math.random() * g.ids.length)];
      if (id) { const r = await api('/api/vote', { token: g.token, entryId: id, vote: Math.random() < 0.8 ? 1 : 0 }); r.status < 300 ? stats.votes++ : stats.errors++; }
    }
  } catch { stats.errors++; }
}, 400);
const probe = setInterval(async () => {
  const id = `probe${seq++}`, g = guests[0];
  pending.set(id, { sentAt: Date.now(), seen: new Set() });
  const r = await api('/api/queue', { token: g.token, song: song(id) }).catch(() => null);
  if (!r || !r.ok) pending.delete(id);
}, 10000);

await new Promise((res) => setTimeout(res, DURATION));
stopping = true; clearInterval(timer); clearInterval(probe);
await new Promise((res) => setTimeout(res, 3000)); // let last frames land
const alive = guests.filter((g) => g.ws.readyState === 1).length;
guests.forEach((g) => g.ws.close());
latencies.sort((a, b) => a - b);
const pct = (p) => latencies[Math.min(latencies.length - 1, Math.floor(latencies.length * p))] ?? null;
console.log(JSON.stringify({ seconds: (Date.now() - t0) / 1000, ...stats, socketsAliveAtEnd: alive, latencyMs: { samples: latencies.length, p50: pct(0.5), p95: pct(0.95), max: latencies.at(-1) ?? null } }, null, 1));
process.exit(0);
