import json
from pathlib import Path
import yaml
from generate_manifests import obj, deploy, svc, write, resources
rate='sum(rate(http_server_requests_seconds_count[5m]))'
p95='histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))'
errors='sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'
availability='up{job="food-ordering-spring"}'
ds={'type':'prometheus','uid':'food-prometheus'}
dashboard={'uid':'food-performance','title':'Food Ordering Application Performance','schemaVersion':39,'version':1,'timezone':'browser','refresh':'10s','time':{'from':'now-15m','to':'now'},'panels':[]}
for i,(title,expr,unit,desc) in enumerate([
('HTTP request rate',rate,'reqps','Requests per second, 5-minute rate.'),
('95th percentile HTTP response latency',p95,'s','Estimated p95 in seconds from Micrometer histogram buckets.'),
('HTTP 5xx response rate',errors+' or vector(0)','reqps','Server errors per second; zero if no 5xx series exists.'),
('Backend scrape availability',availability,'none','1 = Prometheus successfully scrapes the backend service; not Kubernetes Pod readiness.')]):
    dashboard['panels'].append({'id':i+1,'title':title,'description':desc,'type':'timeseries','datasource':ds,'gridPos':{'x':12*(i%2),'y':8*(i//2),'w':12,'h':8},'targets':[{'refId':'A','expr':expr,'datasource':ds,'legendFormat':title,'range':True}],'fieldConfig':{'defaults':{'unit':unit,'min':0},'overrides':[]},'options':{'legend':{'showLegend':True,'displayMode':'list','placement':'bottom'},'tooltip':{'mode':'single'}}})
Path('grafana/dashboard.json').write_text(json.dumps(dashboard,indent=2)+'\n')
datasource={'apiVersion':1,'datasources':[{'name':'Prometheus','type':'prometheus','uid':'food-prometheus','access':'proxy','url':'http://prometheus.food-ordering.svc.cluster.local:9090','isDefault':True,'editable':False}]}
provider={'apiVersion':1,'providers':[{'name':'Food Ordering','orgId':1,'folder':'Food Ordering','type':'file','disableDeletion':False,'allowUiUpdates':True,'options':{'path':'/var/lib/grafana/dashboards'}}]}
alert_query=f'({p95} and ({rate} > 0.1)) or vector(0)'
alert={'apiVersion':1,'groups':[{'orgId':1,'name':'Food latency','folder':'Food Ordering','interval':'30s','rules':[{'uid':'food-p95-latency','title':'Food API p95 latency above 1 second','condition':'C','data':[
{'refId':'A','relativeTimeRange':{'from':300,'to':0},'datasourceUid':'food-prometheus','model':{'refId':'A','expr':alert_query,'instant':True,'range':False,'datasource':ds,'intervalMs':15000,'maxDataPoints':43200}},
{'refId':'B','relativeTimeRange':{'from':0,'to':0},'datasourceUid':'__expr__','model':{'refId':'B','type':'reduce','expression':'A','reducer':'last','datasource':{'type':'__expr__','uid':'__expr__'}}},
{'refId':'C','relativeTimeRange':{'from':0,'to':0},'datasourceUid':'__expr__','model':{'refId':'C','type':'threshold','expression':'B','conditions':[{'evaluator':{'type':'gt','params':[1]},'operator':{'type':'and'},'query':{'params':['C']},'reducer':{'type':'last','params':[]},'type':'query'}],'datasource':{'type':'__expr__','uid':'__expr__'}}}],
'noDataState':'OK','execErrState':'Error','for':'2m','annotations':{'summary':'Food API p95 exceeds 1 second continuously for 2 minutes with traffic above 0.1 requests/s.'},'labels':{'severity':'warning'},'isPaused':False}]}]}
for name,val in [('datasource',datasource),('provider',provider),('alert',alert)]:
    Path('grafana/'+name+'.yaml').write_text(yaml.safe_dump(val,sort_keys=False))
def config(name,filename): return obj('v1','ConfigMap',name,data={Path(filename).name:Path(filename).read_text()})
def mount(name,path): return {'name':name,'mountPath':path,'readOnly':True}
def vol(name): return {'name':name,'configMap':{'name':name}}
prom={'name':'prometheus','image':'prom/prometheus:v2.55.1','args':['--config.file=/etc/prometheus/prometheus.yml','--storage.tsdb.path=/prometheus'],'ports':[{'containerPort':9090}],'volumeMounts':[mount('prometheus-config','/etc/prometheus')],'resources':resources('100m','128Mi','1','512Mi')}
g={'name':'grafana','image':'grafana/grafana:11.4.0','ports':[{'containerPort':3000}],'env':[{'name':'GF_SECURITY_ADMIN_USER','value':'admin'},{'name':'GF_SECURITY_ADMIN_PASSWORD','valueFrom':{'secretKeyRef':{'name':'grafana-auth','key':'password'}}},{'name':'GF_USERS_ALLOW_SIGN_UP','value':'false'}],'volumeMounts':[mount('grafana-datasource','/etc/grafana/provisioning/datasources'),mount('grafana-provider','/etc/grafana/provisioning/dashboards'),mount('grafana-alert','/etc/grafana/provisioning/alerting'),mount('grafana-dashboard','/var/lib/grafana/dashboards')],'resources':resources('100m','128Mi','1','512Mi')}
g['readinessProbe']={'httpGet':{'path':'/api/health','port':3000},'periodSeconds':5,'failureThreshold':6}
g['startupProbe']={'httpGet':{'path':'/api/health','port':3000},'periodSeconds':5,'failureThreshold':60}
names=['grafana-datasource','grafana-provider','grafana-alert','grafana-dashboard']
write('k8s/08-monitoring.yaml',config('prometheus-config','prometheus/prometheus.yml'),*[config(n,'grafana/'+f) for n,f in zip(names,['datasource.yaml','provider.yaml','alert.yaml','dashboard.json'])],deploy('prometheus',prom,[vol('prometheus-config')]),svc('prometheus',9090),deploy('grafana',g,[vol(n) for n in names]),svc('grafana',3000))
Path('prometheus/queries.promql').write_text('\n'.join([rate,p95,errors,availability])+'\n')
