#!/usr/bin/env node
/**
 * Generates controlled mixed latency traffic against /api/debug/slow and /api/menu
 * so p95 HTTP response latency cleanly exceeds 1.0s without starving server threads.
 */

const args = process.argv.slice(2);
function getArg(name, fallback) {
  const idx = args.indexOf(`--${name}`);
  return idx !== -1 && args[idx + 1] ? args[idx + 1] : fallback;
}

const baseUrl = getArg('url', 'http://127.0.0.1:18080').replace(/\/$/, '');
const durationSec = Number(getArg('duration', '210'));
const rps = Number(getArg('rps', '1.5'));
const slowRatio = Number(getArg('slow-ratio', '0.35'));
const delayMs = Number(getArg('delay-ms', '1800'));

const stats = { total: 0, slow: 0, fast: 0, failed: 0, latenciesMs: [] };
const endTime = Date.now() + durationSec * 1000;
const intervalMs = Math.max(150, Math.round(1000 / rps));

async function sendOne() {
  const isSlow = Math.random() < slowRatio;
  const path = isSlow ? `/api/debug/slow?ms=${delayMs}` : '/api/menu';
  const start = performance.now();
  try {
    const res = await fetch(`${baseUrl}${path}`);
    const elapsed = performance.now() - start;
    stats.total++;
    stats.latenciesMs.push(elapsed);
    if (!res.ok) {
      stats.failed++;
    } else if (isSlow) {
      stats.slow++;
    } else {
      stats.fast++;
    }
  } catch {
    stats.total++;
    stats.failed++;
  }
}

console.log(
  `[latency-alert-demo] Target=${baseUrl} duration=${durationSec}s rps=${rps} slowRatio=${slowRatio} delayMs=${delayMs}`
);

let lastReport = Date.now();
while (Date.now() < endTime) {
  void sendOne();
  if (Date.now() - lastReport >= 15000) {
    console.log(
      `[latency-alert-demo] sent=${stats.total} slow=${stats.slow} fast=${stats.fast} failed=${stats.failed}`
    );
    lastReport = Date.now();
  }
  await new Promise((r) => setTimeout(r, intervalMs));
}

await new Promise((r) => setTimeout(r, delayMs + 500));
const sorted = [...stats.latenciesMs].sort((a, b) => a - b);
const p95 = sorted.length ? sorted[Math.floor(sorted.length * 0.95)] : 0;
console.log(
  `[latency-alert-demo] DONE total=${stats.total} slow=${stats.slow} fast=${stats.fast} failed=${stats.failed} clientP95=${p95.toFixed(1)}ms`
);
