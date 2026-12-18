// SaffronBite Baseline Traffic Generator (Node.js ESM)
// Generates steady mixed HTTP traffic including ~3% 5xx via /api/debug/simulate-error
const BASE_URL = process.env.BASE_URL || 'http://localhost:31080';
const DURATION_MS = Number(process.env.DURATION_MS || 180000); // default 3 minutes
const INTERVAL_MS = Number(process.env.INTERVAL_MS || 400);

const menuSample = [
  { id: 1, name: 'Dal Makhani & Naan Combo', price: 189 },
  { id: 2, name: 'Shahi Paneer Roll', price: 159 },
  { id: 3, name: 'Veg Dum Biryani Bowl', price: 199 },
  { id: 4, name: 'Crispy Aloo Tikki Chaat', price: 109 },
  { id: 5, name: 'Rose Falooda Cup', price: 129 },
];

let total = 0;
let ok = 0;
let errors5xx = 0;
const start = Date.now();

async function sendOne() {
  const r = Math.random();
  total++;
  try {
    let res;
    if (r < 0.55) {
      res = await fetch(`${BASE_URL}/api/menu`);
    } else if (r < 0.78) {
      res = await fetch(`${BASE_URL}/health`);
    } else if (r < 0.96) {
      const item = menuSample[Math.floor(Math.random() * menuSample.length)];
      res = await fetch(`${BASE_URL}/api/orders`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ items: [item] }),
      });
    } else {
      res = await fetch(`${BASE_URL}/api/debug/simulate-error`);
    }
    if (res.status >= 500) errors5xx++;
    else ok++;
  } catch {
    errors5xx++;
  }
}

console.log(`Starting SaffronBite baseline traffic against ${BASE_URL} for ${DURATION_MS / 1000}s...`);
const timer = setInterval(async () => {
  await sendOne();
  if (total % 25 === 0) {
    console.log(`[${Math.round((Date.now() - start) / 1000)}s] total=${total} ok=${ok} 5xx=${errors5xx}`);
  }
  if (Date.now() - start >= DURATION_MS) {
    clearInterval(timer);
    console.log(`Baseline traffic complete: total=${total} ok=${ok} 5xx=${errors5xx}`);
  }
}, INTERVAL_MS);
