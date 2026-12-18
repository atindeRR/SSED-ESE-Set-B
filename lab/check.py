import json, urllib.request as http, urllib.parse as url, subprocess, pathlib, datetime
def get(port,path):
    return http.urlopen('http://127.0.0.1:'+str(port)+path,timeout=10).read()
def kube(*args):
    return json.loads(subprocess.check_output(['kubectl','--kubeconfig=.lab/kubeconfig','--context=kind-setb','-n','food-ordering','get',*args,'-o','json']))
checks={}
results={'utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'checks':checks}
for obj in kube('deploy')['items']:
    checks[obj['metadata']['name']]=obj['status'].get('readyReplicas',0)==1
checks['PVC']=kube('pvc','mysql-data')['status']['phase']=='Bound'
checks['menu']=len(json.loads(get(18080,'/api/menu')))==3
checks['health']=json.loads(get(18081,'/health'))['status']=='ok'
checks['histogram']=b'http_server_requests_seconds_bucket' in get(18081,'/actuator/prometheus')
targets=json.loads(get(19090,'/api/v1/targets'))['data']['activeTargets']
checks['target']=any(t['scrapeUrl']=='http://backend:8080/actuator/prometheus' and t['health']=='up' for t in targets)
results['queries']={}
for q in ["sum(rate(http_server_requests_seconds_count[5m]))","histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))","sum(rate(http_server_requests_seconds_count{status=~\"5..\"}[5m]))","sum(rate(http_server_requests_seconds_count{status=~\"5..\"}[5m])) or (0 * sum(rate(http_server_requests_seconds_count[5m])))"]:
    r=json.loads(get(19090,'/api/v1/query?query='+url.quote(q)))['data']['result']
    results['queries'][q]=r
    print(q,r)
checks['queries']=all(list(results['queries'].values())[i] for i in [0,1,3])
print(checks)
pathlib.Path('evidence/results.json').write_text(json.dumps(results,indent=2))
assert all(checks.values()) and all(n in checks for n in ['mysql','backend','frontend','prometheus','grafana'])
