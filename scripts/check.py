"""Exercise a local deployment, then save actual API responses under evidence/."""
from pathlib import Path
import concurrent.futures, http.client, json, subprocess, sys, time, urllib.parse, urllib.request, base64

out = Path('evidence').resolve()
if not out.is_relative_to(Path('D:/ese').resolve()):
    raise ValueError(out)
out.mkdir(exist_ok=True)
mode = sys.argv[1]
url = 'http://127.0.0.1:' + ('8088' if mode == 'compose' else '8081')

def save(name, obj):
    text = obj if isinstance(obj, str) else json.dumps(obj, indent=2)
    (out / (name+'.txt')).write_text(text+'\n', encoding='utf-8')
    print(name, len(text))

def curl(path, body=None, fail=True):
    args = ['curl.exe','-sS','--max-time','12']
    if fail:
        args.append('-f')
    if body:
        args.extend(['-H','Content-Type: application/json','--data',body])
    return subprocess.check_output(args+[url+path], text=True)

def slow(i):
    c = http.client.HTTPConnection('127.0.0.1',18080, timeout=12)
    data = b'{"items":[1]}'
    c.putrequest('POST','/api/orders')
    c.putheader('Content-Type','application/json')
    c.putheader('Content-Length',str(len(data)))
    c.endheaders(data[:2])
    time.sleep(1.6)
    c.send(data[2:])
    r = c.getresponse()
    r.read()
    c.close()
    return r.status

if mode in ('compose','kind'):
    menu = json.loads(curl('/api/menu'))
    order = json.loads(curl('/api/orders','{"items":[1,2]}'))
    health = json.loads(curl('/actuator/health'))
    print(menu, order, health)
    save('q1-'+mode, {'GET /api/menu':menu,'POST /api/orders':order,'GET /actuator/health':health})
    assert len(menu)==3 and 'Demo order received' in str(order) and health['status']=='UP'
    if mode=='kind':
        metrics = curl('/actuator/prometheus')
        assert 'http_server_requests_seconds_bucket' in metrics
        save('q2-actuator',metrics)
elif mode=='traffic':
    for i in range(3):
        print(curl('/api/orders','{"items":null}',False))
        for _ in range(10):
            curl('/api/menu')
        time.sleep(6)
    with concurrent.futures.ThreadPoolExecutor(10) as pool:
        codes = list(pool.map(slow,range(80)))
    save('q2-controlled-test',{'method':'POST /api/orders with 1.6 s pause mid-body, via backend forward','status_codes':codes})
    time.sleep(12)
elif mode=='queries':
    api='http://127.0.0.1:9090/api/v1/'
    targets=json.load(urllib.request.urlopen(api+'targets'))['data']['activeTargets']
    save('q2-targets',targets)
    print([(t['scrapeUrl'],t['health']) for t in targets])
    for p in json.loads(Path('monitoring/grafana-dashboard.json').read_text())['panels']:
        expr=p['targets'][0]['expr']
        data=json.load(urllib.request.urlopen(api+'query?'+urllib.parse.urlencode(dict(query=expr))))
        print(expr, data['data']['result'])
        save('q2-query-'+str(p['id']),dict(query=expr,response=data))
elif mode=='alert':
    pw=dict(x.split('=',1) for x in Path('.env').read_text().splitlines() if '=' in x)['GRAFANA_PASSWORD']
    def graf(path):
        req=urllib.request.Request('http://127.0.0.1:3000/api/'+path,headers={'Authorization':'Basic '+base64.b64encode(('admin:'+pw).encode()).decode()})
        return json.load(urllib.request.urlopen(req))
    rules=graf('prometheus/grafana/api/v1/rules')['data']['groups']
    rule=next(r for group in rules for r in group['rules'] if r['name']=='High p95 latency')
    print(rule['state'],rule['health'])
    save('q2-alert-'+rule['state'],rule)
    dashboard=graf('dashboards/uid/food-ordering')['dashboard']
    assert len(dashboard['panels'])==4
    dashboard['id']=None
    save('q2-dashboard-export',dashboard)
else:
    raise SystemExit('Use compose, kind, traffic, queries or alert')
