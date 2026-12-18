// Generates editable HTML and A4 PDF from actual recorded evidence.
// Set STUDENT_NAME, ROLL_NUMBER, DOCKER_USER, PR_URL before running.
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require('../.tools/report/node_modules/playwright');
const root = path.join(__dirname, '..');
const read = name => {
  const bytes = fs.readFileSync(path.join(root, name));
  const encoding = bytes[0] === 0xff && bytes[1] === 0xfe ? 'utf16le' : 'utf8';
  return bytes.toString(encoding).replace(/^\uFEFF/, '');
};
const escape = text => String(text).replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
const pre = text => `<pre>${escape(text)}</pre>`;
const link = url => `<a href="${escape(url)}">${escape(url)}</a>`;
const figure = (file, caption) => fs.existsSync(path.join(root, 'docs/screenshots', file)) ? `<figure><img src="../screenshots/${file}"><figcaption>${escape(caption)}</figcaption></figure>` : `<p class="pending">Screenshot unavailable: ${escape(caption)}</p>`;
const evidence = name => fs.existsSync(path.join(root, 'docs/evidence', name)) ? pre(read('docs/evidence/' + name)) : `<p class="pending">Not recorded: ${escape(name)}</p>`;

(async () => {
  const student = process.env.STUDENT_NAME;
  const roll = process.env.ROLL_NUMBER;
  if (!student || !roll) throw new Error('STUDENT_NAME and ROLL_NUMBER are required; do not invent student identity.');
  const results = JSON.parse(read('docs/evidence/verification.json'));
  if (!fs.existsSync(path.join(root, 'docs/evidence/order-response.json'))) throw new Error('Real order evidence required before generating the report.');
  const passed = results.filter(check => check.status === 'PASS').length;
  const failed = results.filter(check => check.status === 'FAIL').length;
  const skipped = results.filter(check => check.status === 'SKIP').length;
  const registry = process.env.DOCKER_USER;
  const pr = process.env.PR_URL || 'Not yet submitted';
  const appUrl = process.env.APP_URL || 'http://localhost:8080';
  const promUrl = process.env.PROMETHEUS_URL || 'http://localhost:9090';
  const grafanaUrl = process.env.GRAFANA_URL || 'http://localhost:3000';
  const section = (title, content) => `<section><h2>${escape(title)}</h2>${content}</section>`;
  const imageLinks = registry ? ['frontend','backend'].map(component => link(`https://hub.docker.com/r/${registry}/food-${component}`)).join('<br>') : 'Registry push not verified';
  const rows = results.map(check => `<tr><td>${escape(check.name)}</td><td class="${check.status === 'PASS' ? 'pass' : 'pending'}">${escape(check.status)}</td><td>${escape(check.detail)}</td></tr>`).join('');
  const summaryNames = ['All deployments available', 'MySQL PVC Bound', 'Menu retrieval through Nginx', 'Demo order submission', 'All Prometheus targets UP including both backend pods', 'Grafana dashboard name and four panels', 'Grafana managed latency alert duration and traffic guard'];
  const summaryRows = results.filter(check => summaryNames.includes(check.name)).map(check => `<tr><td>${escape(check.name)}</td><td class="${check.status === 'PASS' ? 'pass' : 'pending'}">${escape(check.status)}</td></tr>`).join('');
  const content = `
<header><p>SSED (AI316B) | End Semester Examination | Set B</p><h1>Deployment and Monitoring of an Online Food Ordering System on Kubernetes</h1><p class="sub">Implementation and executed verification report</p></header>
<table><tr><th>Student</th><td>${escape(student)}</td></tr><tr><th>University roll number</th><td>${escape(roll)}</td></tr><tr><th>Fork</th><td>${link('https://github.com/1kunalsahu/SSED-ESE-Set-B')}</td></tr><tr><th>Pull request</th><td>${pr.startsWith('https://') ? link(pr) : escape(pr)}</td></tr><tr><th>Container images</th><td>${imageLinks}</td></tr><tr><th>Cluster</th><td>Dedicated local Kind cluster, food-ordering namespace</td></tr><tr><th>Application</th><td>${link(appUrl)}</td></tr><tr><th>Prometheus / Grafana</th><td>${link(promUrl)}<br>${link(grafanaUrl)}</td></tr></table>
<p>Executed runtime checks: <strong>${passed} passed, ${failed} failed, ${skipped} skipped</strong>. Local URLs require the cluster on this computer. This report records evidence; it does not assert an examination score.</p>
<table><thead><tr><th>Task summary</th><th>Executed status</th></tr></thead><tbody>${summaryRows}</tbody></table>
${section('Q1 - Docker Containerization', `<p>The supplied Angular app uses a Node 22 build stage and an unprivileged Nginx runtime. Angular output is copied from dist/food-ui/browser. A same-origin Nginx proxy forwards API calls to backend:8080. The backend uses Maven and Java 17 build/runtime stages with non-root UID 10001. Database credentials come from environment variables.</p><h3>Frontend Dockerfile</h3>${pre(read('frontend/Dockerfile'))}<h3>Backend Dockerfile</h3>${pre(read('backend/Dockerfile'))}${pre('./scripts/build.ps1 -RegistryUser YOUR_USERNAME -Version 1.0.0 -Push')}${figure('01-docker-hub-frontend.png','Frontend registry evidence')}${figure('02-docker-hub-backend.png','Backend registry evidence')}<p>Actual build logs and image metadata are saved under docs/evidence. Missing registry evidence is not a successful push.</p>`)}
${section('Q1 - Kubernetes Deployment', `<div class="architecture">Browser → NodePort / Nginx → Spring Boot (2 pods) → MySQL → PVC<br>Prometheus → each backend pod and kube-state-metrics<br>Grafana → Prometheus → managed latency alert</div><p>The namespace, Deployments, ClusterIP/NodePort Services, ConfigMap, generated Secret and PVC are reproducible. MySQL uses Service DNS and a 1 GiB volume. The backend has CPU/memory requests and limits, startup allowance, and readiness/liveness probes on /health. That endpoint runs SELECT 1 to verify actual database connectivity. MySQL uses Recreate to avoid concurrent volume writers.</p>${evidence('kubectl-nodes.txt')}${evidence('kubectl-pods.txt')}${evidence('kubectl-svc.txt')}${evidence('kubectl-pvc.txt')}${evidence('mysql-persistence.txt')}${figure('06-food-menu.png','Supplied Campus Eats menu loaded through Nginx')}${figure('06b-item-selection.png','Customer selects food items')}${figure('07-order-confirmation.png','Successful demo order confirmation')}<h3>Actual order response</h3>${evidence('order-response.json')}<p>The starter API acknowledges demo orders without durable order storage; the database persistence check independently verifies a stored marker survives a new MySQL pod UID.</p>`)}
${section('Q2 - Prometheus Monitoring', `<p>Actuator and Micrometer expose /actuator/prometheus. HTTP histograms include a 1-second bucket. Prometheus discovers each backend pod independently using namespace-scoped RBAC, avoiding Service load-balancing ambiguity across replicas.</p>${pre(read('monitoring/prometheus.yml'))}${figure('08-spring-boot-metrics.png','Live Spring Boot metrics')}${figure('09-prometheus-targets-up.png','Prometheus targets')}${pre('sum(rate(http_server_requests_seconds_count[5m]))')}<p>Request count per second over five minutes.</p>${evidence('query-request_rate.json')}${figure('10-prometheus-request-rate.png','Exact examination request-rate query')}${pre('histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))')}<p>Estimated P95 latency in seconds from aggregated histogram bucket rates.</p>${evidence('query-p95_latency.json')}${figure('11-prometheus-p95-latency.png','Exact examination P95 query')}${pre('sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))')}<p>Server errors per second. An empty vector means no matching observed series. The dashboard uses or vector(0) for zero display. Dashboard/alert queries additionally select API routes so probes and metrics requests do not distort latency.</p>${evidence('query-error_rate.json')}${figure('12-prometheus-5xx-rate.png','Exact examination 5xx query')}`)}
${section('Q2 - Grafana Dashboard', `<p>The provisioned Prometheus data source points to http://prometheus:9090. The exact dashboard title is Food Ordering Application Performance. Panels show HTTP Request Rate (requests/second), P95 HTTP Response Latency (seconds), HTTP 5xx Response Rate (requests/second), and Backend Pod Readiness (count) from kube-state-metrics. The dashboard JSON is committed at monitoring/dashboard.json.</p>${figure('13-grafana-dashboard.png','Complete dashboard with real monitored data')}`)}
${section('Q2 - Grafana Alerting', `<p>High Food Ordering API Latency evaluates every 15 seconds. P95 must exceed 1 second and API traffic must exceed 0.1 requests/second for two consecutive minutes. No data maps to Normal; query failures map to Error. Provisioning is committed at monitoring/alerts.yaml.</p><p>The controlled demo temporarily enables a 1.5-second API endpoint, generates slow traffic, then disables the endpoint in a finally block. Six minutes of normal traffic allows the five-minute query window to recover. The threshold and duration remain unchanged.</p>${pre(read('monitoring/alerts.yaml'))}${figure('14-grafana-alert-normal.png','Observed Normal state')}${figure('15-grafana-alert-pending.png','Observed Pending state')}${figure('16-grafana-alert-firing.png','Observed Firing state')}${figure('17-grafana-alert-recovered.png','Observed Recovery state')}`)}
${section('Verification Results', `<p>Executed runtime checks: ${passed} passed; ${failed} failed; ${skipped} skipped. Build/unit-test evidence and persistence checks are separate and must be considered alongside these results.</p><table><thead><tr><th>Check</th><th>Result</th><th>Detail</th></tr></thead><tbody>${rows}</tbody></table><h3>Static verification</h3>${evidence('static-verification.txt')}<p>The full examination marking allocations and corresponding deliverables are documented in docs/requirement-checklist.md; no marks are self-awarded.</p>`)}
${section('GitHub Submission', `<p>Fork: ${link('https://github.com/1kunalsahu/SSED-ESE-Set-B')}<br>Pull request: ${pr.startsWith('https://') ? link(pr) : escape(pr)}</p>${figure('19-github-repository.png','Fork repository')}${figure('20-github-pull-request.png','Actual submission pull request')}<p>The PR is submitted for review and is not merged.</p>`)}
${section('Conclusion and Limitations', `<p>The report separates executed results from unavailable evidence. Review every failed check and any missing screenshots before submission. MySQL storage persists across pod replacement; deleting the local cluster removes its volumes. Prometheus/Grafana runtime history is ephemeral, with configuration provisioned from Git. The application retains demo order semantics and does not implement payments, durable order records, external notifications, or public hosting.</p>`)}
`;
  const html = `<!doctype html><html lang="en"><meta charset="utf-8"><title>SSED Set B report</title><style>
@page{size:A4;margin:17mm 16mm 20mm}*{box-sizing:border-box}body{font:10pt/1.5 Arial,sans-serif;color:#20313b;margin:0}header{border-top:8px solid #0d6676;padding:14px 0 20px}header p{color:#0d6676;font-weight:bold;font-size:10pt}h1{font-size:25pt;line-height:1.17;color:#103c55}.sub{font-size:13pt;color:#52616a}h2{color:#0d6676;font-size:18pt;border-bottom:2px solid #d5e8ec;padding-bottom:7px}h3{font-size:12pt;color:#103c55}section{break-before:page}h2,h3,figcaption{break-after:avoid}p{orphans:3;widows:3}a{color:#075e79;overflow-wrap:anywhere}table{width:100%;border-collapse:collapse;font-size:9pt;margin:16px 0}th,td{padding:7px 9px;border:1px solid #dce4e8;text-align:left;vertical-align:top;overflow-wrap:anywhere}th{background:#edf3f5;color:#103c55}tr{break-inside:avoid}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#f1f4f6;border-left:3px solid #0d6676;padding:11px;font:8pt/1.45 Consolas,monospace}figure{margin:20px 0;break-inside:avoid}figure img{max-width:100%;max-height:215mm;object-fit:contain}figcaption{font-size:9pt;color:#52616a;margin-top:6px}.pass{color:#167044;font-weight:bold}.pending{color:#915810}.architecture{padding:16px;background:#edf5f5;border:1px solid #b9d5d9;line-height:2}
</style><body>${content}</body></html>`;
  const slug = text => text.replace(/[^a-zA-Z0-9-]+/g, '-').replace(/^-|-$/g, '');
  const base = `SSED-ESE-SetB-${slug(student)}-${slug(roll)}`;
  const output = path.join(root, 'docs/report');
  fs.mkdirSync(output, { recursive: true });
  const htmlPath = path.join(output, base + '.html');
  fs.writeFileSync(htmlPath, html);
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  try {
    const page = await browser.newPage();
    await page.goto(require('node:url').pathToFileURL(htmlPath).href, { waitUntil: 'networkidle' });
    await page.pdf({ path: path.join(output, base + '.pdf'), format: 'A4', printBackground: true, preferCSSPageSize: true, displayHeaderFooter: true, headerTemplate: '<span></span>', footerTemplate: '<div style="font:8px Arial;color:#607079;width:100%;text-align:center">SSED (AI316B) | Set B &nbsp; <span class="pageNumber"></span> / <span class="totalPages"></span></div>' });
  } finally { await browser.close(); }
  console.log(`Generated editable HTML and PDF under docs/report/${base}`);
})().catch(error => { console.error(error.message); process.exitCode = 1; });
