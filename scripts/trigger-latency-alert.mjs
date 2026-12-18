#!/usr/bin/env node
/**
 * Controlled slow-request generator to deterministically push p95 HTTP latency > 1.0s
 * and trigger Grafana alert rule "Food Ordering High p95 Latency" (Normal -> Pending -> Firing).
 * Usage: node scripts/trigger-latency-alert.mjs [baseUrl] [durationSeconds]
 */

const baseUrl = (process.argv[2] || 'http://127.0.0.1:8080').replace(/\/$/, '');
const durationSeconds = Number(process.argv[3] || 300);
const deadline = Date.now() + durationSeconds * 1000;

let fastCount = 0;
let slowCount = 0;
let failCount = 0;

async function req(path) {
  try {
    const res = await fetch(`${baseUrl}${path}`);
    if (!res.ok) failCount++;
  } catch {
    failCount++;
  }
}

console.log(`Sending controlled slow+fast mix (~35% slow @ 1800ms) to ${baseUrl} for ${durationSeconds}s...`);

let i = 0;
while (Date.now() < deadline) {
  i++;
  // Send 1 fast request and 2 slow (1800ms) requests per cycle (~67% > 1.8s => p95 over [5m] quickly exceeds 1.0s)
  await Promise.all([
    req('/api/menu').then(() => { fastCount++; }),
    req('/api/debug/slow?ms=1800').then(() => { slowCount++; }),
    req('/api/debug/slow?ms=1800').then(() => { slowCount++; }),
  ]);

  if (i % 10 === 0) {
    console.log(`[${new Date().toISOString()}] cycles=${i} fast=${fastCount} slow=${slowCount} fail=${failCount}`);
  }
  await new Promise((r) => setTimeout(r, 300));
}

console.log('Stopped latency alert traffic:', { fastCount, slowCount, failCount });
