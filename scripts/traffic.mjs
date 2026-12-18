const base = process.env.APP_URL || 'http://localhost:30080';
const seconds = Number(process.argv[2] || 300);
const slow = process.argv.includes('--slow');
const until = Date.now() + seconds * 1000;
let ok = 0, errors = 0, failed = 0;
async function worker(id) {
  let count = 0;
  while (Date.now() < until) {
    const path = slow ? '/api/demo/slow?delayMs=1500' : '/api/menu';
    try {
      const response = await fetch(base + path);
      if (!response.ok) throw new Error('HTTP ' + response.status + ' at ' + path);
      await response.text();
      ok++;
      if (slow && count++ % 10 === 0) {
        const error = await fetch(base + '/api/demo/error');
        await error.text();
        if (error.status === 500) errors++;
        else throw new Error('Expected controlled 500, got ' + error.status);
      }
    } catch (error) { failed++; console.error(error.message); }
    await new Promise(resolve => setTimeout(resolve, slow ? 50 : 200));
  }
}
await Promise.all(Array.from({length: 4}, (_, id) => worker(id)));
console.log(JSON.stringify({base, seconds, slow, ok, controlled500: errors, unexpectedFailures: failed}));
if (failed) process.exitCode = 1;
