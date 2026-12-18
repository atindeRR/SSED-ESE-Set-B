"""Exercise real HTTP routes and save browser and API evidence on a disposable cluster."""
import concurrent.futures as cf
import json
import os
import threading
import shutil
import time
from pathlib import Path
from urllib.parse import urlencode

import requests
from playwright.sync_api import sync_playwright

OUT = Path('evidence')
G = 'http://localhost:3000'
P = 'http://127.0.0.1:9090'
API = 'http://127.0.0.1:8082'
auth = ('admin', os.environ['GF_PASSWORD'])
stop = threading.Event()


def get(url, **params):
    response = requests.get(url, params=params, auth=auth if url.startswith(G + '/') else None, timeout=15)
    response.raise_for_status()
    return response.json()


def save(name, value):
    (OUT / name).write_text(json.dumps(value, indent=2) + '\n')


def traffic(path, delay):
    while not stop.is_set():
        try:
            requests.get(API + path, timeout=6)
        except requests.RequestException as error:
            print(error)
        stop.wait(delay)


def screenshot(page, name, url=None, wait=2200):
    if url and url.startswith(G + '/'):
        marker = {'05-dashboard': 'HTTP request rate', '06-alert': 'Food Ordering P95',
                  '07-rules': 'Food Ordering P95'}[name]
        for attempt in range(3):
            page.goto(url, wait_until='domcontentloaded', timeout=60000)
            try:
                page.get_by_text(marker, exact=False).first.wait_for(timeout=20000)
                break
            except Exception:
                print(name, page.locator('body').inner_text()[:350])
                if attempt == 2:
                    page.screenshot(path=str(OUT / ('debug-' + name + '.png')))
                    raise
    elif url:
        page.goto(url, wait_until='domcontentloaded', timeout=45000)
    page.wait_for_timeout(wait)
    page.screenshot(path=str(OUT / (name + '.png')), full_page=True)
    print('Captured', name, page.title())


def test(browser):
    page = browser.new_page(viewport={'width': 1550, 'height': 990})
    page.on('response', lambda r: print('HTTP', r.status, r.url.split('?')[0]) if r.status >= 400 else None)
    page.on('pageerror', lambda e: print('Browser error', str(e)[:250]))
    page.on('requestfailed', lambda r: print('Request failed', r.url.split('?')[0], r.failure))
    page.goto('http://127.0.0.1:8080')
    page.locator('article').first.wait_for()
    assert page.locator('article').count() == 3
    screenshot(page, '01-menu', wait=300)
    for _ in range(5):
        page.locator('article button').first.click()
        page.wait_for_timeout(1400)
        if page.get_by_text('Demo order received', exact=False).is_visible():
            break
    page.get_by_text('Demo order received', exact=False).wait_for()
    screenshot(page, '02-order', wait=300)
    login = page.request.post(G + '/login', data={'user': 'admin', 'password': auth[1]})
    assert login.ok, login.status
    for _ in range(30):
        try:
            dashboard = get(G + '/api/dashboards/uid/food-performance')
            break
        except requests.HTTPError:
            time.sleep(2)
    save('dashboard-export.json', dashboard['dashboard'])
    queries = [p['targets'][0]['expr'] for p in dashboard['dashboard']['panels']]
    save('alert-rule.json', get(G + '/api/v1/provisioning/alert-rules/food-p95'))
    with cf.ThreadPoolExecutor(max_workers=7) as workers:
        try:
            workers.submit(traffic, '/api/menu', .22)
            workers.submit(traffic, '/internal/error', 4)
            time.sleep(15)
            for _ in range(5):
                workers.submit(traffic, '/internal/slow', .05)
            started = time.monotonic()
            state = ''
            trace = []
            while time.monotonic() - started < 265:
                groups = get(G + '/api/prometheus/grafana/api/v1/rules')['data']['groups']
                rules = [r for g in groups for r in g['rules'] if 'Food Ordering' in r.get('name', '') or r.get('uid') == 'food-p95']
                if not rules:
                    print('Rule groups:', [(g['name'], len(g['rules'])) for g in groups])
                if rules:
                    rule = rules[0]
                    state = rule['state'].lower()
                    event = dict(seconds=round(time.monotonic()-started), state=state,
                                 health=rule.get('health'), evaluation=rule.get('lastEvaluation'))
                    trace.append(event)
                    print(event)
                    save('evaluations.json', trace)
                    save('alert-status.json', rule)
                    if state == 'firing':
                        break
                time.sleep(10)
            targets = get(P + '/api/v1/targets')['data']['activeTargets']
            save('targets.json', targets)
            screenshot(page, '03-targets', P + '/targets')
            samples = requests.get(API + '/actuator/prometheus', timeout=10)
            samples.raise_for_status()
            (OUT/'metrics.txt').write_text('\n'.join(line for line in samples.text.splitlines()
                if line.startswith('http_server_requests_seconds_')) + '\n')
            results = {}
            for i, query in enumerate(queries, 1):
                result = get(P+'/api/v1/query', query=query)['data']['result']
                results[query] = result
                print(query, result)
                save('queries.json', results)
                url = P + '/graph?' + urlencode({'g0.expr':query, 'g0.tab':1, 'g0.range_input':'5m'})
                screenshot(page, '04-query-' + str(i), url)
            screenshot(page, '05-dashboard', G + dashboard['meta']['url']+'?orgId=1&from=now-5m&to=now&theme=dark&kiosk', 6000)
            screenshot(page, '06-alert', G + '/alerting/grafana/food-p95/view', 4500)
            screenshot(page, '07-rules', G + '/alerting/list?view=state', 3500)
            assert any(t['health']=='up' and t['labels']['job']=='food-ordering-spring' for t in targets)
            assert all(results.values()), results
            assert all(float(r[0]['value'][1])>0 for r in results.values())
            assert state == 'firing', state
        finally:
            stop.set()


with sync_playwright() as playwright:
    chromium = playwright.chromium.launch(executable_path=shutil.which('google-chrome'), args=['--no-sandbox', '--disable-dev-shm-usage'])
    try:
        test(chromium)
    finally:
        chromium.close()
