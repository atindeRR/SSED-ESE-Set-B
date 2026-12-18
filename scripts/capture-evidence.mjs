import { chromium } from '../.runtime/node_modules/playwright/index.mjs';
import { readFile, writeFile } from 'node:fs/promises';
const password = (await readFile('.runtime/secrets.env','utf8')).match(/^GRAFANA_ADMIN_PASSWORD=(.+)$/m)[1].trim();
const browser = await chromium.launch({channel:'chrome',headless:true});
const context = await browser.newContext({viewport:{width:1600,height:1100}});
const page = await context.newPage();
await page.goto('http://localhost:30080', {waitUntil:'domcontentloaded'});
await page.getByRole('heading',{name:'Margherita Pizza'}).waitFor();
await page.screenshot({path:'evidence/frontend-menu.png',fullPage:true});
await page.getByRole('button',{name:'Place demo order'}).first().click();
await page.getByText(/Demo order received/).waitFor();
await page.screenshot({path:'evidence/frontend-order.png',fullPage:true});
await page.goto('http://localhost:19090/targets',{waitUntil:'domcontentloaded'});
await page.getByText('food-ordering-spring',{exact:false}).first().waitFor();
await page.waitForTimeout(2000);
await page.screenshot({path:'evidence/prometheus-targets.png',fullPage:true});
const queries = [
'sum(rate(http_server_requests_seconds_count[5m]))',
'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))',
'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'
];
for (let i=0;i<queries.length;i++) {
  await page.goto('http://localhost:19090/query?g0.expr='+encodeURIComponent(queries[i])+'&g0.tab=table&g0.range_input=15m',{waitUntil:'domcontentloaded'});
  await page.waitForTimeout(3000);
  await writeFile('evidence/promql-'+(i+1)+'-browser.txt',await page.locator('body').innerText());
  await page.screenshot({path:'evidence/promql-'+(i+1)+'.png',fullPage:true});
}
const login = await context.request.post('http://localhost:13000/login',{data:{user:'admin',password}});
if (!login.ok()) throw new Error('Grafana login failed: '+login.status());
await page.goto('http://localhost:13000/d/food-ordering-performance/food-ordering-application-performance?from=now-15m&to=now&refresh=15s',{waitUntil:'domcontentloaded'});
await page.getByText('HTTP Request Rate',{exact:true}).first().waitFor();
await page.waitForTimeout(5000);
await page.screenshot({path:'evidence/grafana-dashboard.png',fullPage:true});
await writeFile('evidence/dashboard-browser.txt',await page.locator('body').innerText());
await page.goto('http://localhost:13000/alerting/grafana/food-high-http-latency/view',{waitUntil:'domcontentloaded'});
await page.waitForTimeout(3000);
await page.screenshot({path:'evidence/grafana-alert.png',fullPage:true});
await writeFile('evidence/alert-browser.txt',await page.locator('body').innerText());
await browser.close();
console.log('Captured genuine application, Prometheus, PromQL, Grafana dashboard and alert screenshots.');
