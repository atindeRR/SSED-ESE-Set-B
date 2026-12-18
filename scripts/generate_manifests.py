import json
from pathlib import Path
import yaml
N='food-ordering'
def meta(name): return {'name': name,'namespace': N}
def obj(api,kind,name,**kwargs): return {'apiVersion':api,'kind':kind,'metadata':meta(name),**kwargs}
def write(path,*docs):
    Path(path).write_text(yaml.safe_dump_all(docs,sort_keys=False))
def env(name,key,secret=False):
    return {'name':name,'valueFrom':{'secretKeyRef' if secret else 'configMapKeyRef':{'name':'food-db-secret' if secret else 'food-config','key':key}}}
def svc(name,port,node=False):
    spec={'type':'NodePort' if node else 'ClusterIP','selector':{'app':name},'ports':[{'name':'http' if name!='mysql' else 'mysql','port':port,'targetPort':port}]}
    if node: spec['ports'][0]['nodePort']=30080
    return obj('v1','Service',name,spec=spec)
def deploy(name,container,volumes=None):
    spec={'containers':[container]}
    if volumes: spec['volumes']=volumes
    d=obj('apps/v1','Deployment',name,spec={'replicas':1,'selector':{'matchLabels':{'app':name}},'template':{'metadata':{'labels':{'app':name}},'spec':spec}})
    if name=='mysql': d['spec']['strategy']={'type':'Recreate'}
    return d
def probe(path,port,period=10):
    return {'httpGet':{'path':path,'port':port},'periodSeconds':period,'timeoutSeconds':5,'failureThreshold':3}
def resources(cpu,mem,lcpu,lmem):
    return {'requests':{'cpu':cpu,'memory':mem},'limits':{'cpu':lcpu,'memory':lmem}}
write('k8s/00-namespace.yaml',{'apiVersion':'v1','kind':'Namespace','metadata':{'name':N}})
write('k8s/01-configmap.yaml',obj('v1','ConfigMap','food-config',data={'DB_HOST':'mysql.food-ordering.svc.cluster.local','DB_NAME':'food','SERVER_PORT':'8080','LAB_LOAD_TEST_ENABLED':'false'}))
write('k8s/02-secret.yaml',obj('v1','Secret','food-db-secret',type='Opaque',stringData={'MYSQL_USER':'food','MYSQL_PASSWORD':'replace-local-demo-password','MYSQL_ROOT_PASSWORD':'replace-local-demo-root-password'}))
write('k8s/03-database-pvc.yaml',obj('v1','PersistentVolumeClaim','mysql-data',spec={'accessModes':['ReadWriteOnce'],'resources':{'requests':{'storage':'1Gi'}}}))
mysql={'name':'mysql','image':'mysql:8.4','ports':[{'containerPort':3306}],
'env':[env('MYSQL_DATABASE','DB_NAME'),env('MYSQL_USER','MYSQL_USER',True),env('MYSQL_PASSWORD','MYSQL_PASSWORD',True),env('MYSQL_ROOT_PASSWORD','MYSQL_ROOT_PASSWORD',True)],
'volumeMounts':[{'name':'data','mountPath':'/var/lib/mysql'}],'resources':resources('100m','256Mi','1','1Gi'),
'startupProbe':{'exec':{'command':['sh','-c','mysqladmin ping -h 127.0.0.1 --silent']},'periodSeconds':5,'failureThreshold':60},
'readinessProbe':{'exec':{'command':['sh','-c','mysqladmin ping -h 127.0.0.1 --silent']},'periodSeconds':5}}
write('k8s/04-database.yaml',deploy('mysql',mysql,[{'name':'data','persistentVolumeClaim':{'claimName':'mysql-data'}}]),svc('mysql',3306))
backend={'name':'backend','image':'food-backend:local','imagePullPolicy':'IfNotPresent','ports':[{'containerPort':8080}],
'env':[env('DB_HOST','DB_HOST'),env('DB_NAME','DB_NAME'),env('SERVER_PORT','SERVER_PORT'),env('LAB_LOAD_TEST_ENABLED','LAB_LOAD_TEST_ENABLED'),env('SPRING_DATASOURCE_USERNAME','MYSQL_USER',True),env('SPRING_DATASOURCE_PASSWORD','MYSQL_PASSWORD',True),{'name':'SPRING_DATASOURCE_URL','value':'jdbc:mysql://$(DB_HOST):3306/$(DB_NAME)'}],
'resources':resources('100m','256Mi','1','768Mi'),'readinessProbe':probe('/health',8080,5),'livenessProbe':probe('/health',8080),
'startupProbe':dict(probe('/health',8080,5),failureThreshold=60)}
write('k8s/05-backend.yaml',deploy('backend',backend),svc('backend',8080))
frontend={'name':'frontend','image':'food-frontend:local','imagePullPolicy':'IfNotPresent','ports':[{'containerPort':80}],'resources':resources('50m','64Mi','250m','128Mi'),'readinessProbe':probe('/',80),'livenessProbe':probe('/',80)}
write('k8s/06-frontend.yaml',deploy('frontend',frontend),svc('frontend',80,True))
write('k8s/07-ingress.yaml',obj('networking.k8s.io/v1','Ingress','food-ordering',spec={'rules':[{'host':'food.local','http':{'paths':[{'path':'/','pathType':'Prefix','backend':{'service':{'name':'frontend','port':{'number':80}}}}]}}]}))
