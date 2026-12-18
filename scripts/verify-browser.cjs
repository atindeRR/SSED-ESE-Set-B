const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const { chromium } = require('../.tools/node_modules/playwright');

const prometheus = 'http://127.0.0.1:9090';
const grafana = 'http://127.0.0.1:3000';
const queries = [
    ['request-rate', 'sum(rate(http_server_requests_seconds_count[5m]))'],
    ['p95-latency', 'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))'],
    ['5xx-rate', 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'],
    ['ready-pods', 'sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})'],
];

async function openGrafana(page) {
    await page.goto(grafana + '/login');
    await page.locator('input[name="user"]').fill('admin');
    await page.locator('input[name="password"]').fill(process.env.GRAFANA_PASSWORD);
    await page.getByRole('button', { name: 'Log in', exact: true }).click();
    await page.waitForURL(url => url.pathname !== '/login');
}

async function verifyStorefront(page) {
    await page.goto('http://127.0.0.1:8080');
    await page.getByRole('heading', { name: 'Margherita Pizza' }).waitFor();
    assert.equal(await page.getByRole('button', { name: 'Place demo order' }).count(), 3);
    await page.getByRole('button', { name: 'Place demo order' }).first().click();
    await page.getByText(/Demo order received.*FOOD-/).waitFor();
    await page.screenshot({ path: 'evidence/q1-storefront-order.png', fullPage: true });
}

async function verifyMonitoring(page) {
    await page.goto(prometheus + '/targets');
    await page.getByText('food-ordering-spring', { exact: false }).first().waitFor();
    await page.getByText('kube-state-metrics', { exact: false }).first().waitFor();
    await page.screenshot({ path: 'evidence/q2-prometheus-targets.png', fullPage: true });

    const results = {};
    for (const [name, query] of queries) {
        const params = new URLSearchParams({ query });
        const response = await fetch(prometheus + '/api/v1/query?' + params);
        assert.equal(response.ok, true);
        const data = await response.json();
        assert.equal(data.status, 'success');
        assert.equal(data.data.result.length, 1, name);
        const sample = Number(data.data.result[0].value[1]);
        assert(Number.isFinite(sample), name);
        assert(sample > 0, name);
        if (name === 'p95-latency') assert(sample > 1, name);
        if (name === 'ready-pods') assert.equal(sample, 1);
        results[name] = { query, sample: data.data.result[0].value };

        if (name === 'ready-pods') continue;
        const graph = new URLSearchParams({ 'g0.expr': query, 'g0.tab': 'table' });
        await page.goto(prometheus + '/query?' + graph);
        await page.getByText(/Result series:\s*1\b/).waitFor();
        await page.screenshot({ path: 'evidence/q2-' + name + '.png', fullPage: true });
    }
    await fs.writeFile('evidence/q2-promql-results.json', JSON.stringify(results, null, 2) + '\n');

    await openGrafana(page);
    await page.goto(grafana + '/alerting/grafana/food-ordering-p95/view');
    await page.getByText(/Food Ordering API p95 latency above 1 second/).first().waitFor();
    await page.getByText(/Firing/i).first().waitFor();
    await page.screenshot({ path: 'evidence/q2-grafana-alert-firing.png', fullPage: true });

    await page.goto(grafana + '/d/food-ordering-performance?from=now-10m&to=now');
    for (const panel of ['HTTP request rate', 'HTTP response latency (p95)', 'HTTP 5xx response rate', 'Ready backend Pods']) {
        await page.getByText(panel, { exact: true }).first().waitFor();
    }
    await page.locator('.uplot canvas').first().waitFor();
    await page.screenshot({ path: 'evidence/q2-grafana-dashboard.png', fullPage: true });

    const dashboardResponse = await page.request.get(grafana + '/api/dashboards/uid/food-ordering-performance');
    assert.equal(dashboardResponse.ok(), true);
    const { dashboard } = await dashboardResponse.json();
    assert.equal(dashboard.panels.length, 4);
    delete dashboard.id;
    await fs.writeFile('evidence/q2-grafana-dashboard-export.json', JSON.stringify(dashboard, null, 2) + '\n');
}

async function main() {
    const browser = await chromium.launch();
    try {
        const page = await browser.newPage({ viewport: { width: 1440, height: 1080 } });
        if (process.argv[2] === 'q1') {
            await verifyStorefront(page);
        } else {
            await verifyMonitoring(page);
        }
    } finally {
        await browser.close();
    }
}

main().catch(error => {
    console.error(error);
    process.exitCode = 1;
});
