import { readFile, writeFile } from 'node:fs/promises';
const password = (await readFile('.runtime/secrets.env','utf8')).match(/^GRAFANA_ADMIN_PASSWORD=(.+)$/m)[1].trim();
const base = 'http://localhost:13000';
const headers = {Authorization: 'Basic ' + Buffer.from('admin:' + password).toString('base64')};
async function get(path) {
 const response = await fetch(base + path,{headers});
 if (!response.ok) throw new Error(path + ' HTTP ' + response.status + ': ' + await response.text());
 return response.json();
}
const dashboard = await get('/api/dashboards/uid/food-ordering-performance');
if (dashboard.dashboard.title !== 'Food Ordering Application Performance') throw new Error('Wrong dashboard');
if (dashboard.dashboard.panels.length !== 4) throw new Error('Expected four panels');
await writeFile('evidence/grafana-dashboard-api.json', JSON.stringify(dashboard,null,2));
const exported = dashboard.dashboard;
exported.id = null;
await writeFile('grafana/dashboards/food-ordering-dashboard.json', JSON.stringify(exported,null,2) + '\n');
const datasource = await get('/api/datasources/uid/prometheus/health');
if (datasource.status !== 'OK') throw new Error('Data source health: ' + JSON.stringify(datasource));
await writeFile('evidence/grafana-datasource.json',JSON.stringify(datasource,null,2));
const rules = await get('/api/v1/provisioning/alert-rules');
if (!rules.some(r => r.title === 'High HTTP Response Latency' && r.for === '2m')) throw new Error('Alert rule missing');
await writeFile('evidence/grafana-alert-rules.json',JSON.stringify(rules,null,2));
const states = await get('/api/prometheus/grafana/api/v1/rules');
await writeFile('evidence/grafana-alert-status.json',JSON.stringify(states,null,2));
console.log(JSON.stringify({dashboard:exported.title,panels:exported.panels.length,datasource:datasource.status,rules:rules.length,states},null,2));
