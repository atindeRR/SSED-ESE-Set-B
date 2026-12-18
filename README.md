# Campus Eats | AI316B Set B

Angular 18 runs behind Nginx. Browser requests to /api go to the Spring Boot 3.3.5 backend on port 8080. The menu stays in memory. Each demo order is written to MySQL 8.4 before the API responds. Both health routes check SQL. See [initial inspection](INSPECTION.md) and [exam](EXAM.md).

## Build and publish

Use PowerShell, Git, Docker Desktop in Linux container mode, kubectl and either [Kind](https://kind.sigs.k8s.io/docs/user/quick-start/) or [Minikube](https://minikube.sigs.k8s.io/docs/start/). Helm is optional and unused. Multi-stage Dockerfiles supply Node 20, Maven and Java 17. Run at repository root.

~~~powershell
docker build -t 1sakshi2/food-frontend:v1 frontend
docker build -t 1sakshi2/food-backend:v1 backend
docker login
docker push 1sakshi2/food-frontend:v1
docker push 1sakshi2/food-backend:v1
~~~

Maven Central returned 429 during testing. The successful build used a temporary build stage seeded from the local Maven repository with Google's Maven Central mirror. Retry after rate limiting clears or configure a Maven mirror for central at https://maven-central.storage-download.googleapis.com/maven2/.

## Kubernetes

Use one cluster. For a fresh Kind setup run the following once. Skip creation on an existing food cluster. On this PC the downloaded tools are under $env:TEMP\setb-tools.

~~~powershell
$env:Path += ";$env:TEMP\setb-tools"
kind create cluster --name food
$ctx='kind-food'
kind load docker-image 1sakshi2/food-frontend:v1 1sakshi2/food-backend:v1 --name food
~~~

For Minikube use these commands instead.

~~~powershell
minikube start --driver=docker
$ctx='minikube'
minikube image load 1sakshi2/food-frontend:v1
minikube image load 1sakshi2/food-backend:v1
~~~

Run both scripts. deploy.ps1 applies k8s/ in order and injects new random database passwords into 02-secret.yaml in memory on first deployment. Never apply the blank Secret template separately. Keep the Secret with its PVC. monitor.ps1 provisions Grafana access and applies the root Kustomization from prometheus/, grafana/ and monitoring/.

~~~powershell
./deploy.ps1 $ctx
./monitor.ps1 $ctx
kubectl config use-context $ctx
kubectl get nodes
kubectl get namespaces
kubectl -n food-ordering get pods,deployments,services,pvc,configmaps,secrets
kubectl -n monitoring get pods,deployments,services
kubectl -n food-ordering logs deploy/backend --tail=20
kubectl -n food-ordering logs deploy/mysql --tail=10
~~~

Frontend NodePort 30080 routes to port 80. backend:8080 and mysql:3306 are internal ClusterIP Services. Use separate terminals for loopback forwarding on Windows.

~~~powershell
kubectl -n food-ordering port-forward svc/frontend 18081:80
kubectl -n monitoring port-forward svc/prometheus 19091:9090
kubectl -n monitoring port-forward svc/grafana 13001:3000
~~~

Open http://127.0.0.1:18081/ and http://127.0.0.1:19091/targets and http://127.0.0.1:13001/d/campus-eats after forwarding. Sign in as admin using the generated value copied privately below. Clear the clipboard after use.

~~~powershell
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String((kubectl -n monitoring get secret grafana-login -o jsonpath='{.data.password}'))) | Set-Clipboard
$base='http://127.0.0.1:18081'
$menu=Invoke-RestMethod "$base/api/menu"
$body=@{items=@($menu[0])} | ConvertTo-Json -Depth 5
Invoke-RestMethod "$base/api/orders" -Method Post -Body $body -ContentType application/json
./verify.ps1 $base http://127.0.0.1:19091
~~~

## Monitoring

Prometheus scrapes backend.food-ordering.svc.cluster.local:8080/actuator/prometheus every 15 seconds. [Food Ordering Application Performance](grafana/dashboard.json) graphs requests/s, p95 seconds, 5xx/s and scrape availability. With one replica, up is a proxy for reachability. It does not measure individual pod readiness. A missing error series displays as zero on the dashboard.

~~~promql
sum(rate(http_server_requests_seconds_count[5m]))

histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))

sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))

up{job="food-ordering-spring"}
~~~

[High Backend API Latency](grafana/alert.yaml) evaluates every 30 seconds. The API-only five-minute p95 must exceed one second at 0.1 or more requests/s for two continuous minutes. This excludes probes and scrapes. No traffic evaluates to zero. Monitoring history is ephemeral.

## Local Compose verification

For a new Compose run create an ignored .env with MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD and GF_SECURITY_ADMIN_PASSWORD using unique generated passwords. Run docker compose up -d then ./verify.ps1. The Compose network alias reproduces the scrape hostname. Open http://127.0.0.1:18080/ and /api/menu on that origin, http://127.0.0.1:19090/targets and http://127.0.0.1:13000/d/campus-eats.

[Compose results](evidence/compose.txt) show 0.157 requests/s, p95 around 3.09 ms, no 5xx series and up=1. [MySQL restart](evidence/restart.txt) retained the order ID. A temporary 1.4 second insert delay during 135 demo POSTs produced [Pending](evidence/initial-alert.txt) then [Firing](evidence/alert-now.txt). The trigger was removed. [Browser captures](evidence/) show the Compose test. capture.cjs uses Playwright and Chrome.

## Recovery and cleanup

For Pending PVCs check kubectl get storageclass. For failed pulls preload local images and restart the affected deployment. Inspect kubectl describe pod in the relevant namespace for probe errors. Allow two scrapes before querying rates. For submission capture terminal outputs above, Docker Hub Tags, the three Prometheus graph results and Grafana Alerting > Alert rules.

Stop port forwards with Ctrl+C. docker compose down preserves its volume. kubectl delete namespace food-ordering monitoring removes the deployments and database claim. Only use this on a dedicated lab cluster after saving required data.


## Verified Minikube run

Minikube v1.39.0 with Kubernetes v1.37.0 ran all five workloads Ready. See [resources, health, orders and PromQL](evidence/minikube.txt), [pod replacement](evidence/pod-restart.txt), [Grafana checks](evidence/grafana-minikube.txt), [dashboard](evidence/minikube-dashboard.png), [alert](evidence/minikube-alert.png), [targets](evidence/minikube-targets.png) and [registry digests](evidence/push.txt). Screenshots prefixed minikube- are from Kubernetes. The earlier Compose captures document the controlled alert firing. The Minikube rule was healthy and inactive.

Run ./check-minikube.ps1 to start missing loopback forwards and repeat the API and metrics checks. It also forwards http://127.0.0.1:18082/health and http://127.0.0.1:18082/api/menu directly. Local URLs only work on the host while forwarding. capture-minikube.cjs requires Chrome and the Playwright Node module.

The five-minute sample had 0.328 requests/s, 259 ms p95 and 0.011 errors/s. The metrics endpoint identified five HTTP 500 responses on /health from JDBC connection failures during the database interruption. The order ID matched after kubectl -n food-ordering rollout restart deployment/mysql and SQL lookup on the replacement pod. The backend originally restarted twice waiting for MySQL. deploy.ps1 now waits for MySQL before applying the backend.

Registry pulls stalled and Kind's multi-platform import failed on a missing digest. For Docker Desktop with this containerd-based Minikube node, the following binary pipeline worked in PowerShell 7.7. Use PowerShell 7.4 or later for binary pipes.

~~~powershell
foreach ($image in 'mysql:8.4','1sakshi2/food-backend:v1','1sakshi2/food-frontend:v1','prom/prometheus:v3.5.0','grafana/grafana:11.6.5') {
  docker image save --platform linux/amd64 $image | docker exec -i minikube ctr -n k8s.io images import --platform linux/amd64 -
}
~~~

Kind was also verified Ready and stopped to conserve memory. The Minikube cluster remains active.

