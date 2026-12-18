# Campus Eats · Online Food Ordering System

**SSED AI316B • End Semester Examination • Set B**

Vikas Kumar Singh · University roll number **202401100400210** · Section **AIML-C**

[Fork](https://github.com/VikasKSingh05/SSED-ESE-Set-B) · [Original paper](docs/exam.md) · [Checklist and evidence](docs/evidence/README.md)

The supplied Angular 18.2 standalone component displays three menu items and places one demo order per click. There is no cart or Angular router. Spring Boot 3.3.5 now validates and stores each submitted item list in MySQL before acknowledging it. The fixed Java menu needs no seed inserts. Q1 and Q2 use one backend replica in `food-ordering`.

```mermaid
flowchart TD
  U[Browser] --> N[NodePort 30080]
  N --> F[frontend Service 80] --> A[Angular + Nginx 80]
  A -->|/api/| B[backend ClusterIP 8080] --> S[Spring Boot 8080]
  S --> M[mysql ClusterIP 3306] --> D[MySQL 8.4.5]
  D --> V[mysql-data PVC 1 Gi RWO]
  P[Prometheus 9090] -->|/actuator/prometheus| B
  G[Grafana 3000] --> P
  R[Grafana alert evaluation every 30s] --> G
```

## Submission links

[Pull request #32](https://github.com/atindeRR/SSED-ESE-Set-B/pull/32) · [Passed integration test](https://github.com/VikasKSingh05/SSED-ESE-Set-B/actions/runs/50260685140) · [Final report](https://github.com/VikasKSingh05/SSED-ESE-Set-B/blob/feat/set-b-kubernetes-monitoring/output/pdf/AI316B-Set-B-Vikas-Kumar-Singh.pdf)

## Browser evidence

[Menu](docs/evidence/q1/menu.png) · [Order confirmation](docs/evidence/q1/confirmed.png) · [Prometheus target](docs/evidence/q2/targets.png) · [Alert history](docs/evidence/q2/history.png)

![Grafana dashboard during the controlled test](docs/evidence/q2/dashboard.png)

## Build and publish

Use PowerShell from the repository root, Docker with Linux containers, Git, kubectl with Kustomize, Node 22 for the scripts, and Kind or Minikube. Allow about 4 GiB for Kubernetes and free space for images. No Helm, external database or cloud service is needed. The Docker builds provide npm, Maven 3.9.9 and Java 17. The starter includes no unit tests. The backend package step runs the Maven test lifecycle.

| Image on Docker Hub | Build context |
|---|---|
| [vikasksingh05/food-ordering-frontend:v1.0.0](https://hub.docker.com/r/vikasksingh05/food-ordering-frontend/tags) | frontend/ · npm ci, production build, dist/food-ui/browser served by Nginx |
| [vikasksingh05/food-ordering-backend:v1.0.0](https://hub.docker.com/r/vikasksingh05/food-ordering-backend/tags) | backend/ · food-api-1.0.0.jar, UID 10001 |

Skip publishing to use the submitted images. For your own registry change the owner and tag in both application manifests and Compose. Use a new tag for every rebuild to avoid stale cached layers.

```powershell
docker login
$owner = 'vikasksingh05'
foreach ($app in 'frontend','backend') {
  $tag = "${owner}/food-ordering-${app}:v1.0.0"
  docker build -t $tag $app
  if ($LASTEXITCODE) { throw "Build failed" }
  docker image inspect $tag --format '{{.RepoTags}} {{.Id}} {{.Architecture}}'
  docker push $tag
  if ($LASTEXITCODE) { throw "Push failed" }
}
```

### Local development

For the Compose alternative, copy `.env.example` to an untracked `.env`, fill both values with distinct random passwords, then run `docker compose up -d`. Use the same application and backend URLs below. Stop with `docker compose down` before port forwarding. Compose keeps its own named volume. For live Angular edits with the Compose API, run `cd frontend; npm.cmd ci; npx.cmd ng serve --host 127.0.0.1 --proxy-config proxy.json` and open http://127.0.0.1:4200. Set proxy.json to port 8080 for a native API. For native Java set SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD for an existing MySQL database with table creation privileges and run `mvn spring-boot:run` under backend.

## Run the examination deployment

Use a dedicated local context. If a cluster already exists, verify its nodes, current context, available storage, monitoring services and exporters first. The following example uses Kind. The equivalent Minikube setup is `minikube start -p food-lab --driver=docker --cpus=3 --memory=4096` with `$ctx='food-lab'`.

```powershell
kind create cluster --name food-set-b --image kindest/node:v1.33.1 --wait 180s
$ctx='kind-food-set-b'
kubectl config current-context
kubectl --context $ctx get nodes,sc
kubectl --context $ctx get svc -A
kubectl kustomize k8s
kubectl kustomize monitoring
./scripts/deploy.ps1 -Context $ctx
./scripts/verify.ps1 -Context $ctx
$forwards = ./scripts/forward.ps1 -Context $ctx
$forwards
```

`scripts/deploy.ps1` creates the namespace, food-config, random food-db and grafana-admin Secrets if absent, PVC and Services. It waits for MySQL, backend and frontend in order, then applies monitoring with Kustomize. The numbered YAML uses the namespace passed by the script. The example Secret is excluded from Kustomize. For manual provisioning copy it to ignored `k8s/secret.yaml`, replace both placeholders and use `kubectl create -f k8s/secret.yaml` after namespace creation. Base64 is reversible encoding. Limit access to Secrets. Only MySQL receives the root password.

The ConfigMap supplies mysql, 3306, food and SERVER_PORT. The app connects as foodapp. The SQL initializer creates the orders table if absent. Recreate avoids simultaneous MySQL writers. Initial SQL failures stop Java startup so Kubernetes retries. Both backend probes use process health at /health. An outage after startup can leave the Pod ready while writes return 503. The menu still works and the pool can reconnect. Use the smoke test to check database writes.

| Service | Loopback access with forwards | Internal destination |
|---|---|---|
| Campus Eats | http://127.0.0.1:8081 | frontend:80 |
| API | http://127.0.0.1:18080/health | backend:8080 |
| Prometheus | http://127.0.0.1:19090/targets | prometheus:9090 |
| Grafana | http://127.0.0.1:13000/d/food-performance | grafana:3000 |

These URLs work on the forwarding machine only. Without an Ingress controller the frontend uses NodePort. On Minikube use `minikube -p food-lab service frontend -n food-ordering --url` and keep its tunnel open on Windows. Forwards bind to individual Pods and end on Pod replacement. Recreate a lost forward, for example `kubectl --context $ctx -n food-ordering port-forward svc/backend 18080:8080`.

## API and persistence

```powershell
$base='http://127.0.0.1:8081'
Invoke-RestMethod "$base/api/menu"
Invoke-RestMethod "$base/api/orders" -Method Post -ContentType application/json -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod http://127.0.0.1:18080/health
curl.exe -fsS http://127.0.0.1:18080/actuator/prometheus | Select-String '^http_server_requests_seconds_(bucket|sum|count)'
node scripts/check.mjs smoke
./scripts/persistence.ps1 -Context $ctx
```

GET menu returns an array of id, name and price objects. POST accepts 1–100 items with known integer IDs and optional integer quantity 1–100. The response includes message, FOOD-prefixed orderId and items. Prices are demo input, unsuitable for billing. Health returns `{"status":"ok"}`. Smoke creates one order, checks invalid requests, health and metrics. Persistence creates an order, reads it via SQL, restarts just the MySQL Deployment, checks the row again and submits a recovery order through Nginx.

## Prometheus and Grafana

`monitoring/kustomization.yaml` mounts prometheus.yml and provisions Grafana from datasources.yaml, dashboards.yaml, food-ordering-performance.json and alerting.yaml. The file provider reads /var/lib/food. Reapply with `kubectl --context $ctx apply -k monitoring` after edits. ConfigMap name hashes trigger new Pods. History and manual Grafana edits are ephemeral.

```powershell
node scripts/check.mjs traffic http://127.0.0.1:8081 90 1 200
node scripts/check.mjs queries
```

Arguments after traffic are frontend URL, seconds, concurrent workers and maximum total requests. Use loopback forwards only. Traffic uses GET menu with 500 ms pauses. At http://127.0.0.1:19090/query execute each expression separately. Check `up{job="food-ordering-backend"}` is 1 and inspect the last scrape error under Targets. The single static target backend:8080 is scraped every 15 seconds. Use per-Pod discovery before scaling.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Rate converts each cumulative request counter into an average increase per second over five minutes and handles resets. Sum combines series into requests per second.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Buckets count observations up to each upper bound. Sum the bucket rates while retaining le. The estimated P95 in seconds is the duration within which about 95% of requests completed. A dedicated one-second boundary makes the alert threshold meaningful.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

This measures HTTP 500–599 responses per second. An empty vector is expected before a server error occurs.

The exported dashboard contains the full scoped queries. They select `job="food-ordering-backend",uri=~"/api/(menu|orders|demo/slow)"` to exclude probes and scrapes. Allow two or more scrape samples. P95 may be NaN when idle. The 5xx panel substitutes zero only with traffic counter samples and a healthy target. **Backend Scrape Availability** tracks up on this cluster without kube-state-metrics. Use kube_deployment_status_replicas_available for backend if that exporter is installed.

Sign in to Grafana as admin. On a trusted Windows machine the following copies the generated password to the clipboard without printing it. Paste in the login form and clear the clipboard.

```powershell
$encoded = kubectl --context $ctx -n food-ordering get secret grafana-admin -o jsonpath='{.data.password}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($encoded)) | Set-Clipboard
# After login
Set-Clipboard -Value ' '
```

Check Connections → Data sources → Food Prometheus (UID food-prom, http://prometheus:9090). Open **Food Ordering Application Performance**. If importing manually on a separate Grafana instance, create the same datasource UID and use Dashboards → New → Import with the JSON export.

### Controlled latency exercise

Open http://127.0.0.1:13000/alerting/list and expand **Food Ordering - High P95 API Latency**. Run on an isolated lab only. The script replaces the single backend twice, causing short API interruptions.

```powershell
./scripts/demo.ps1 -Context $ctx | Tee-Object .local-alert.log
```

Every 30 seconds Grafana evaluates whether P95 exceeds one second and the estimated five-minute count is at least ten. Both boolean results must be true continuously for two minutes. A failed scrape or absent series yields NoData, query errors yield Error. Check those states separately from a latency warning. No external contact point is required.

The script checks Grafana via its API, sets DEMO_SLOW=true, starts a dedicated backend forward, records a baseline, issues sequential 1.75-second requests for 330 seconds and switches to normal traffic for 350 seconds. Expect normal (inactive), pending, firing and recovery. Nginx blocks the demo path. If interrupted, run `kubectl --context $ctx -n food-ordering set env deploy/backend DEMO_SLOW-` and wait for rollout. Reopen the backend forward before repeating smoke checks.

## Verification and submission

The [evidence index](docs/evidence/README.md) maps each rubric item to the local results, browser and PowerShell screenshots and reproducible commands. During the controlled test, Grafana reported Pending at 08:46 UTC, Firing at 08:48 and Normal at 08:55. The dashed line below marks one second.

![Measured API performance during the controlled test](docs/evidence/q2/timeline.svg)

The fork runs .github/workflows/verify.yml on deployment, monitoring and test changes to feat/set-b-kubernetes-monitoring. It creates a disposable Kind cluster, uses the same published images, exercises the system and saves results. Expect roughly 17 minutes including the controlled delay and recovery. For the local run on Windows, Kind was installed in .local outside Git. Use a local Kind installation on PATH for the commands above. If Docker Desktop uses the containerd image store and importing a multi-platform image fails, export one platform and import the archive, for example:

```powershell
docker image save --platform linux/amd64 -o "$env:TEMP/food-mysql.tar" mysql:8.4.5
kind load image-archive "$env:TEMP/food-mysql.tar" --name food-set-b
```

Submit the fork and the open PR to atindeRR/SSED-ESE-Set-B (master) together with the project and evidence. GitHub fork metadata confirmed Set B despite the Set A reference in the paper.

## Troubleshooting and cleanup

* Start with `./scripts/verify.ps1 -Context $ctx`. For failures use `kubectl --context $ctx -n food-ordering describe pod POD_NAME` and `kubectl --context $ctx -n food-ordering logs deploy/backend --previous`. Check resource pressure, OOM events, image architecture, public tag access and registry limits. For offline Minikube use `minikube -p food-lab image load IMAGE:TAG`.
* For Pending storage inspect `kubectl get sc,pv` and PVC events. Enable the local provisioner on Minikube if missing. Never delete a claim to fix authentication. Existing MySQL data retains original credentials. Restore the matching Secret or rotate users inside MySQL first. Back up before schema changes.
* For 502/504 check backend EndpointSlices, readiness, DNS and port 8080. For blank pages inspect JS bundle requests and confirm /api/menu returns JSON. For missing series check the actual URI/status labels, job, histogram buckets and traffic window. Check Grafana provisioning errors with `kubectl -n food-ordering logs deploy/grafana`.
* Stop only your own forwards. To remove workloads while keeping database storage, credentials and configuration use the commands below.

```powershell
$forwards | ForEach-Object { Stop-Process -Id $_.Id -ErrorAction SilentlyContinue }
kubectl --context $ctx delete -k monitoring
kubectl --context $ctx -n food-ordering delete deployment,service frontend backend mysql
```

**Permanent data loss** occurs if the PVC, namespace or local cluster is deleted. Only after exporting required data and confirming disposal use `kubectl --context $ctx delete namespace food-ordering`. Keep Moodle submission separate from the GitHub PR.
