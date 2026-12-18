#!/usr/bin/env node
/**
 * Generates steady mixed baseline HTTP traffic (menu, health, demo orders, and
 * controlled 5xx errors) against the Food Ordering frontend/backend endpoint
 * so Prometheus scrapes realistic request rate, latency histograms, and 5xx rate.
 */

const args = process.argv.slice(2);
function getArg(name, fallback) {
  const idx = args.indexOf(`--${name}`);
  return idx !== -1 && args[idx + 1] ? args[idx + 1] : fallback;
}

const baseUrl = getArg('url', 'http://127.0.0.1:18080').replace(/\/$/, '');
const durationSec = Number(getArg('duration', '150'));
const rps = Number(getArg('rps', '2'));
const errorRate = Number(getArg('error-rate', '0.04'));

const menuSamples = [
  { id: 1, name: 'Margherita Pizza', price: 249 },
  { id: 2, name: 'Veg Burger', price: 129 },
  { id: 3, name: 'Pasta Alfredo', price: 199 },
];

const stats = { total: 0, ok: 0, err5xx: 0, otherErr: 0, latenciesMs: [] };
const endTime = Date.now() + durationSec * 1000;
const intervalMs = Math.max(100, Math.round(1000 / rps));

async function sendOne(seq) {
  const roll = Math.random();
  let path = '/api/menu';
  let options = { method: 'GET' };

  if (roll < errorRate) {
    path = '/api/debug/simulate-error';
  } else if (seq % 25 === 0) {
    path = '/api/orders';
    const item = menuSamples[seq % menuSamples.length];
    options = {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ items: [item] }),
    };
  } else if (roll > 0.85) {
    path = '/health';
  }

  const start = performance.now();
  try {
    const res = await fetch(`${baseUrl}${path}`, options);
    const elapsed = performance.now() - start;
    stats.total++;
    stats.latenciesMs.push(elapsed);
    if (res.status >= 500) {
      stats.err5xx++;
    } else if (res.ok) {
      stats.ok++;
    } else {
      stats.otherErr++;
    }
  } catch {
    stats.total++;
    stats.otherErr++;
  }
}

console.log(
  `[baseline-traffic] Target=${baseUrl} duration=${durationSec}s rps=${rps} errorRate=${errorRate}`
);

let seq = 0;
let lastReport = Date.now();
while (Date.now() < endTime) {
  seq++;
  void sendOne(seq);
  if (Date.now() - lastReport >= 15000) {
    console.log(
      `[baseline-traffic] sent=${stats.total} ok=${stats.ok} 5xx=${stats.err5xx} other=${stats.otherErr}`
    );
    lastReport = Date.now();
  }
  await new Promise((r) => setTimeout(r, intervalMs));
}

await new Promise((r) => setTimeout(r, 1500));
const sorted = [...stats.latenciesMs].sort((a, b) => a - b);
const p95 = sorted.length ? sorted[Math.floor(sorted.length * 0.95)] : 0;
console.log(
  `[baseline-traffic] DONE total=${stats.total} ok=${stats.ok} 5xx=${stats.err5xx} other=${stats.otherErr} p95=${p95.toFixed(1)}ms`
);
