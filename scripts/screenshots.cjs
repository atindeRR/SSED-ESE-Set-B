// npm install --prefix .tools/report --ignore-scripts playwright@1.58.2
// Requires the live deployment; screenshots are never synthesized.
const { chromium } = require('../.tools/report/node_modules/playwright');
const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const contextName = process.env.KUBE_CONTEXT || 'kind-food-ordering';
const output = path.join(__dirname, '../docs/screenshots');
const application = process.env.APP_URL || 'http://localhost:8080';
const prometheus = process.env.PROMETHEUS_URL || 'http://localhost:9090';
const grafana = process.env.GRAFANA_URL || 'http://localhost:3000';

(async () => {
  fs.mkdirSync(output, { recursive: true });
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const page = await context.newPage();
  const shot = async name => { await page.screenshot({ path: path.join(output, name), fullPage: true }); console.log(`Captured ${name}`); };
  try {
    await page.goto(application, { waitUntil: 'networkidle' });
    await page.getByRole('heading', { name: 'Margherita Pizza' }).waitFor();
    await shot('06-food-menu.png');
    await page.getByRole('button', { name: 'Select item', exact: true }).first().click();
    await page.getByRole('button', { name: 'Select item', exact: true }).last().click();
    await shot('06b-item-selection.png');
    const responsePromise = page.waitForResponse(response => response.url().endsWith('/api/orders') && response.request().method() === 'POST');
    await page.getByRole('button', { name: 'Place demo order', exact: true }).click();
    const response = await responsePromise;
    if (!response.ok()) throw new Error(`Order failed: ${response.status()}`);
    await page.getByRole('status').filter({ hasText: 'Demo order received' }).waitFor();
    await shot('07-order-confirmation.png');
    await page.goto(application + '/actuator/prometheus');
    await page.screenshot({ path: path.join(output, '08-spring-boot-metrics.png'), fullPage: false });
    await page.goto(prometheus + '/targets', { waitUntil: 'networkidle' });
    await shot('09-prometheus-targets-up.png');
    const queries = [
      ['10-prometheus-request-rate.png', 'sum(rate(http_server_requests_seconds_count[5m]))'],
      ['11-prometheus-p95-latency.png', 'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))'],
      ['12-prometheus-5xx-rate.png', 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))']
    ];
    for (const [name, query] of queries) {
      await page.goto(prometheus + '/query?g0.expr=' + encodeURIComponent(query) + '&g0.tab=0', { waitUntil: 'networkidle' });
      await shot(name);
    }
    const secret = JSON.parse(execFileSync('kubectl', ['--context', contextName, '-n', 'food-ordering', 'get', 'secret', 'food-secrets', '-o', 'json'], { encoding: 'utf8' }));
    const password = Buffer.from(secret.data.GF_SECURITY_ADMIN_PASSWORD, 'base64').toString('utf8');
    await page.goto(grafana + '/login', { waitUntil: 'networkidle' });
    await page.locator('input[name=user]').fill('admin');
    await page.locator('input[name=password]').fill(password);
    await page.getByRole('button', { name: 'Log in', exact: true }).click();
    await page.waitForURL(url => !url.pathname.endsWith('/login'));
    const skip = page.getByRole('button', { name: 'Skip', exact: true });
    if (await skip.isVisible()) await skip.click();
    await page.goto(grafana + '/d/food-performance?from=now-15m&to=now&refresh=15s', { waitUntil: 'networkidle' });
    await page.getByText('HTTP Request Rate', { exact: true }).waitFor();
    await shot('13-grafana-dashboard.png');
    await page.goto(grafana + '/alerting/grafana/food-api-high-latency/view', { waitUntil: 'networkidle' });
    await page.getByText('High Food Ordering API Latency', { exact: false }).first().waitFor();
    const label = process.env.ALERT_SCREENSHOT || 'alert-observed';
    await shot(label + '.png');
  } finally { await browser.close(); }
})().catch(error => { console.error(error.message); process.exitCode = 1; });
