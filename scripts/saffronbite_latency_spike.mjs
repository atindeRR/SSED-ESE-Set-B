// SaffronBite Latency Spike Generator (Node.js ESM)
// Drives ~1.5 req/s with ~40% hitting /api/debug/slow?ms=1800 to trigger p95 > 1s alert
const BASE_URL = process.env.BASE_URL || 'http://localhost:31080';
const DURATION_MS = Number(process.env.DURATION_MS || 240000); // default 4 minutes
const INTERVAL_MS = Number(process.env.INTERVAL_MS || 650);

let total = 0;
let slowCount = 0;
const start = Date.now();

async function sendOne() {
  total++;
  const hitSlow = Math.random() < 0.42;
  try {
    if (hitSlow) {
      slowCount++;
      await fetch(`${BASE_URL}/api/debug/slow?ms=1800`);
    } else {
      await fetch(`${BASE_URL}/api/menu`);
    }
  } catch {}
}

console.log(`Starting SaffronBite latency spike against ${BASE_URL} for ${DURATION_MS / 1000}s...`);
const timer = setInterval(() => {
  sendOne();
  if (total % 20 === 0) {
    console.log(`[${Math.round((Date.now() - start) / 1000)}s] total=${total} slow=${slowCount}`);
  }
  if (Date.now() - start >= DURATION_MS) {
    clearInterval(timer);
    console.log(`Latency spike complete: total=${total} slow=${slowCount}`);
  }
}, INTERVAL_MS);
