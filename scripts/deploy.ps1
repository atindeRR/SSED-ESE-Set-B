param([switch]$LoadImages,[switch]$SkipCompose)
$ErrorActionPreference='Stop'
$env:TEMP='D:\ese\tmp'
$env:TMP=$env:TEMP
$env:DOCKER_CONFIG='D:\ese\.docker'
$env:KUBECONFIG='D:\ese\.kube\config'
$env:MINIKUBE_HOME='D:\ese\.minikube'
$env:VBOX_USER_HOME='D:\ese\vbox-home'
if(!(Get-Location).Path.StartsWith('D:\ese\')){throw 'Run from the Set B project on D:'}
function Confirm-Step {if($LASTEXITCODE){throw "Failed (exit $LASTEXITCODE)"}}
$kubeargs=@('--cache-dir=D:\ese\.kube\cache','--context=kind-ssed-ese')
function Invoke-Cluster {kubectl.exe @kubeargs @args;Confirm-Step}
New-Item -ItemType Directory -Force evidence|Out-Null
python.exe -B scripts/credentials.py
Confirm-Step
if(!$SkipCompose){
 docker.exe compose up -d --no-build --pull never --wait --wait-timeout 180
 Confirm-Step
 try {
  curl.exe --retry 35 --retry-delay 3 --retry-connrefused -fsS http://127.0.0.1:8088/api/menu
  Confirm-Step
  docker.exe compose ps|Tee-Object evidence/q1-compose-ps.txt
  python.exe -B scripts/check.py compose
  Confirm-Step
 } finally {docker.exe compose down}
}
Invoke-Cluster apply -f k8s/00-namespace.yaml -f monitoring/00-namespace.yaml
python.exe -B scripts/credentials.py --apply
Confirm-Step
Invoke-Cluster apply -f k8s/01-configmap.yaml -f k8s/03-database-pvc.yaml
if($LoadImages){
 if($PSVersionTable.PSVersion -lt [version]'7.4'){throw 'Use PowerShell 7.4+ for binary pipes'}
 docker.exe image save --platform linux/amd64 mysql:8.0 aditi9569/food-frontend:1.0.0 aditi9569/food-backend:1.0.1 | docker.exe exec -i ssed-ese-control-plane ctr -n k8s.io images import --platform linux/amd64 -
 Confirm-Step
}
Invoke-Cluster apply -f k8s/04-database.yaml -f k8s/05-backend.yaml -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml
foreach($name in 'mysql','backend','frontend'){
 Invoke-Cluster -n food-ordering rollout status "deployment/$name" --timeout=180s
}
Invoke-Cluster -n food-ordering get 'pods,svc,pvc' -o wide | Tee-Object evidence/q1-kubernetes.txt
foreach($cm in 'prom-config','grafana-config','food-dashboard'){
 $files=switch($cm){
  'prom-config' {'prometheus/prometheus.yml'}
  'grafana-config' {'monitoring/datasource.yaml','monitoring/dashboard-provider.yaml','monitoring/grafana-alert-rule.yaml'}
  'food-dashboard' {'monitoring/grafana-dashboard.json'}
 }
 $opts=@($files|ForEach-Object {"--from-file=$_"})
 kubectl.exe @kubeargs -n monitoring create configmap $cm @opts --dry-run=client -o yaml | kubectl.exe @kubeargs apply -f -
 Confirm-Step
}
Invoke-Cluster apply -f monitoring/01-kube-state-metrics.yaml -f monitoring/02-prometheus.yaml -f monitoring/03-grafana.yaml
Invoke-Cluster -n monitoring get 'pods,svc' -o wide | Tee-Object evidence/q2-kubernetes.txt
