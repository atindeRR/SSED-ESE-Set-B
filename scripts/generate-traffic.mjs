#!/usr/bin/env node
/**
 * Reproducible baseline mixed-traffic generator for Q2 Prometheus & Grafana verification.
 * Usage: node scripts/generate-traffic.mjs [baseUrl] [durationSeconds]
 */

const baseUrl = (process.argv[2] || 'http://127.0.0.1:8080').replace(/\/$/, '');
const durationSeconds = Number(process.argv[3] || 150);
const deadline = Date.now() + durationSeconds * 1000;

const stats = { ok: 0, order: 0, err5xx: 0, failed: 0 };

async function hit(path, options = {}) {
  try {
    const res = await fetch(`${baseUrl}${path}`, options);
    if (res.status >= 500) stats.err5xx++;
    else if (res.ok) stats.ok++;
    else stats.failed++;
  } catch {
    stats.failed++;
  }
}

console.log(`Generating baseline mixed traffic against ${baseUrl} for ${durationSeconds}s...`);

let tick = 0;
while (Date.now() < deadline) {
  tick++;
  const tasks = [
    hit('/api/menu'),
    hit('/health'),
    hit('/api/orders'),
  ];

  // Every 10th tick (~3% error rate), trigger 1 controlled 500 so Query 3 & Panel 3 show real 5xx rate
  if (tick % 10 === 0) {
    tasks.push(hit('/api/debug/simulate-error'));
  }

  // Every 8th tick, place a lightweight demo order
  if (tick % 8 === 0) {
    tasks.push(
      hit('/api/orders', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ items: [{ id: 1, name: 'Margherita Pizza', price: 249 }] }),
      }).then(() => { stats.order++; })
    );
  }

  await Promise.all(tasks);
  if (tick % 20 === 0) {
    console.log(`[${new Date().toISOString()}] ticks=${tick} ok=${stats.ok} orders=${stats.order} err5xx=${stats.err5xx} failed=${stats.failed}`);
  }
  await new Promise((r) => setTimeout(r, 800));
}

console.log('Finished baseline traffic:', stats);
