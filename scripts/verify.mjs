import { mkdir, writeFile } from 'node:fs/promises';
import assert from 'node:assert/strict';
const app = process.env.APP_URL || 'http://localhost:30080';
const backend = process.env.BACKEND_URL || 'http://localhost:18081';
const prom = process.env.PROMETHEUS_URL || 'http://localhost:19090';
await mkdir('evidence', {recursive:true});
const frontend = await fetch(app);
assert.equal(frontend.status, 200);
assert.match(await frontend.text(), /app-root/);
const menu = await (await fetch(app + '/api/menu')).json();
assert.equal(menu.length, 3);
const response = await fetch(app + '/api/orders', {
  method:'POST', headers:{'Content-Type':'application/json'},
  body:JSON.stringify({items:[menu[0]]})
});
assert.equal(response.status, 200);
const order = await response.json();
assert.equal(order.message, 'Demo order received');
assert.ok(order.orderId.startsWith('FOOD-'));
const health = await (await fetch(backend + '/health')).json();
assert.equal(health.status, 'ok');
const dbHealth = await (await fetch(backend + '/actuator/health')).json();
assert.equal(dbHealth.status, 'UP');
const metrics = await (await fetch(backend + '/actuator/prometheus')).text();
for (const metric of ['http_server_requests_seconds_count', 'http_server_requests_seconds_bucket']) {
  assert.ok(metrics.includes(metric), 'Missing actual metric: ' + metric);
}
await writeFile('evidence/metrics.txt', metrics);
const targets = await (await fetch(prom + '/api/v1/targets')).json();
assert.equal(targets.status, 'success');
const target = targets.data.activeTargets.find(t => t.labels.job === 'food-ordering-spring');
assert.equal(target?.health, 'up');
await writeFile('evidence/targets.json', JSON.stringify(targets,null,2));
const expressions = [
  'sum(rate(http_server_requests_seconds_count[5m]))',
  'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))',
  'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))',
  'sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})'
];
const queries = [];
for (const expr of expressions) {
  const result = await (await fetch(prom + '/api/v1/query?query=' + encodeURIComponent(expr))).json();
  assert.equal(result.status, 'success');
  assert.ok(result.data.result.length > 0, 'No data: ' + expr);
  assert.ok(Number.isFinite(Number(result.data.result[0].value[1])), 'Non-finite value: ' + expr);
  queries.push({expr, ...result});
}
await writeFile('evidence/queries.json', JSON.stringify(queries,null,2));
await writeFile('evidence/application.json', JSON.stringify({
  checkedAt:new Date().toISOString(),app,backend,menu,order,health,dbHealth,frontendStatus:frontend.status
},null,2));
console.log('PASS: frontend, menu, order, health, DB health, actual HTTP histogram, target UP, all four PromQL queries.');
