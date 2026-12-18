const { chromium } = require('playwright-core');
const dashboard = require('../prometheus/grafana/food-ordering-dashboard.json');

const app = 'http://127.0.0.1:8088';
const prometheus = 'http://127.0.0.1:9090';
const grafana = 'http://127.0.0.1:3000';
const alertTitle = 'Food Ordering p95 HTTP latency above 1 second';

async function captureEvidence() {
    const browser = await chromium.launch({
        executablePath: process.env.CHROME_PATH,
        args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });

    try {
        const context = await browser.newContext({
            viewport: { width: 1440, height: 1050 },
            httpCredentials: {
                username: 'admin',
                password: process.env.GRAFANA_TEST_PASSWORD,
                origin: grafana,
            },
        });
        const page = await context.newPage();
        page.setDefaultTimeout(25000);

        await page.goto(app);
        await page.getByRole('heading', { name: 'Margherita Pizza' }).waitFor();
        await page.getByRole('button', { name: 'Place demo order' }).first().click();
        await page.getByText(/Demo order received.*FOOD-/).waitFor();
        await page.screenshot({ path: 'evidence/application.png' });

        await page.goto(prometheus + '/targets');
        await page.getByText('food-ordering-spring').filter({ visible: true }).first().waitFor();
        await page.getByText('kube-state-metrics').filter({ visible: true }).first().waitFor();
        await page.screenshot({ path: 'evidence/prometheus-targets.png' });

        const filenames = ['request-rate', 'p95-latency', 'server-error-rate'];
        for (const [index, name] of filenames.entries()) {
            const query = new URL('/query', prometheus);
            query.searchParams.set('g0.expr', dashboard.panels[index].targets[0].expr);
            query.searchParams.set('g0.tab', '1');
            query.searchParams.set('g0.range_input', '15m');
            await page.goto(query.href);
            await page.waitForFunction(() => /Result series:\s*1/.test(document.body.innerText));
            await page.screenshot({ path: 'evidence/' + name + '.png' });
        }

        const dashboardUrl = grafana + '/d/food-ordering-performance?from=now-10m&to=now';
        await page.goto(dashboardUrl);
        for (const { title } of dashboard.panels) {
            await page.getByText(title, { exact: true }).first().waitFor();
        }
        await page.waitForFunction(() => Array.from(document.querySelectorAll('canvas'))
            .filter((canvas) => canvas.width > 0 && canvas.height > 0).length >= 4);
        await page.screenshot({ path: 'evidence/grafana-dashboard.png' });

        await page.goto(grafana + '/alerting/grafana/food-p95-over-one-second/view');
        await page.getByText(alertTitle, { exact: true }).first().waitFor();
        await page.waitForFunction(() => {
            const main = document.querySelector('main, [role=main]') || document.body;
            return main && /\b(Alerting|Firing)\b/.test(main.innerText) && !main.innerText.includes('Loading ...');
        });
        await page.screenshot({ path: 'evidence/grafana-alert.png' });
    } finally {
        await browser.close();
    }
}

captureEvidence().catch((error) => {
    console.error(error);
    process.exitCode = 1;
});
