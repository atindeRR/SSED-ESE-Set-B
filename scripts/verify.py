import json, os, threading, time
from pathlib import Path
from urllib.parse import urlencode
import requests
from playwright.sync_api import sync_playwright

web, api, prom, graf = [os.environ[x] for x in ('frontend','backend','prometheus','grafana')]
auth=('admin', os.environ['GRAFANA_PASSWORD'])
out=Path('evidence')
def write(name,data):
    (out/(name+'.json')).write_text(json.dumps(data,indent=2))
def get(url):
    r=requests.get(url,auth=auth if url.startswith(graf+'/') else None,timeout=10)
    r.raise_for_status()
    return r.json()
def traffic():
    while True:
        try:
            requests.get(api+'/demo/slow',timeout=5)
            requests.get(api+'/demo/error',timeout=5)
            requests.get(web+'/api/menu',timeout=5)
        except requests.RequestException:
            time.sleep(1)
assert requests.get(api+'/demo/error',timeout=5).status_code==500
for _ in range(3):
    threading.Thread(target=traffic,daemon=True).start()
with sync_playwright() as pw:
    browser=pw.chromium.launch()
    page=browser.new_page(viewport={'width':1440,'height':1000})
    def snap(name):
        page.screenshot(path=str(out/(name+'.png')),full_page=True)
    def visit(url):
        page.goto(url,wait_until='domcontentloaded',timeout=45000)
    def show(name,data):
        write(name,data)
        visit((out/(name+'.json')).resolve().as_uri())
        page.add_style_tag(content='pre {white-space:pre-wrap;overflow-wrap:anywhere;font:19px/1.45 monospace;padding:18px}')
        snap(name)
    for name in ("cluster","mysql"):
        visit((out/(name+".txt")).resolve().as_uri())
        snap(name)
    visit(web)
    page.get_by_text('Margherita Pizza').wait_for()
    snap('menu')
    page.get_by_role('button',name='Place demo order').first.click()
    page.get_by_text('Demo order received',exact=False).wait_for()
    snap('order')
    print('Angular menu and demo order passed')
    raw=requests.get(api+'/actuator/prometheus',timeout=10).text
    assert 'http_server_requests_seconds_bucket' in raw
    (out/'metrics.txt').write_text(raw)
    visit(api+'/actuator/prometheus')
    page.screenshot(path=str(out/'actuator.png'))
    target=get(prom+'/api/v1/targets')['data']['activeTargets']
    assert any(t['health']=='up' and t['labels']['job']=='food-api' for t in target)
    show('targets',target)
    dashboard=get(graf+'/api/dashboards/uid/food-perf')['dashboard']
    write('dashboard',dashboard)
    rule=get(graf+'/api/v1/provisioning/alert-rules/food-latency')
    show('alert-config',rule)
    rules=graf+'/api/prometheus/grafana/api/v1/rules'
    firing=False
    for attempt in range(36):
        groups=get(rules)['data']['groups']
        current=[r for group in groups for r in group['rules'] if r.get('name')==rule['title']]
        if current:
            r=current[0]
            state=r['state'].lower()
            print('Grafana',state,r.get('health'),r.get('lastError',''))
            write('evaluation',current)
            if state in ('firing','alerting'):
                firing=True
                break
        time.sleep(7)
    show('evaluation',current)
    for i,panel in enumerate(dashboard['panels'],1):
        q=panel['targets'][0]['expr']
        result=get(prom+'/api/v1/query?'+urlencode({'query':q}))
        values=result['data']['result']
        assert values and float(values[0]['value'][1])>0,(q,result)
        print(q,values)
        show('query-'+str(i),dict(query=q,response=result))
    assert page.request.post(graf+'/login',data={'user':auth[0],'password':auth[1]}).ok
    visit(graf+'/d/food-perf/food-ordering-application-performance?from=now-5m&to=now&kiosk')
    page.get_by_text('95th percentile latency',exact=False).first.wait_for()
    time.sleep(6)
    snap('grafana')
    visit(graf+'/alerting/list')
    time.sleep(5)
    snap('alerts')
    browser.close()
    assert firing,'No sustained alert observed'
