# Campus Eats on Kubernetes

## Student details

| Field | Details |
| --- | --- |
| Name | Vishal Prajapati |
| University roll number | 2400291530214 |
| Branch and Section | AI/ML – C |
| Subject | SSED |
| Course code | AI316B |
| Set | B |
| Date | 18/12/2026 |

[GitHub fork](https://github.com/VishalPrajapati3112/SSED-ESE-Set-B) · [Pull request #11](https://github.com/atindeRR/SSED-ESE-Set-B/pull/11) · [Combined Word report](SSED-Set-B-2400291530214.docx) · [Evidence](evidence/) · [Grafana export](evidence/dashboard-export.json)

Angular 18 calls relative `/api` paths. Nginx serves the compiled frontend and forwards API requests to `backend:8080`. Spring Boot 3.3.5 uses JDBC to save validated orders in MySQL 8.4. Prometheus scrapes the same backend that handles orders. Grafana reads Prometheus and evaluates the latency alert.

### Observed run on 18 December 2026

All five Pods were Ready and the database PVC was Bound. The browser received HTTP 201 for a Margherita Pizza order. Its row survived replacement of the MySQL Pod. During controlled traffic, the sampled request rate was 1.612 requests/s, p95 was 1.763 s and the HTTP 5xx rate was 0.0451 errors/s. The alert entered [Pending](evidence/alert-pending.png) at 14:02:10 IST and [Firing](evidence/alert-firing.png) at 14:04:10 IST. The demo routes were then disabled. See the [dashboard screenshot](evidence/08-dashboard.png) and [deployment output](evidence/cluster.txt).

The rule [returned to Normal](evidence/alert-recovered.png) at 14:09:10 IST after the test. The corresponding [evaluation record](evidence/alert-recovered.json) shows healthy execution.

## Docker Hub publication

Both tags were visible while signed out. Each screenshot shows the pull command, platform, compressed size and abbreviated Linux manifest digest.

| Image | Docker Hub Tags page | Screenshot | Linux/amd64 digest prefix |
| --- | --- | --- | --- |
| `vishalprajapati214/food-ui:set-b-v1` | [Frontend tags](https://hub.docker.com/r/vishalprajapati214/food-ui/tags) | [Angular and Nginx](evidence/dockerhub-ui.png) | `4ef403b29476` |
| `vishalprajapati214/food-api:set-b-v1` | [Backend tags](https://hub.docker.com/r/vishalprajapati214/food-api/tags) | [Spring Boot](evidence/dockerhub-api.png) | `046ee1c188d3` |

The [Docker CLI screenshot](evidence/images.png) shows the top-level OCI index digests. Docker Hub lists the platform manifests inside those indexes. Run these read-only commands to compare both levels without rebuilding.

```powershell
docker buildx imagetools inspect vishalprajapati214/food-ui:set-b-v1
docker buildx imagetools inspect vishalprajapati214/food-api:set-b-v1
```

## Evidence by task

| Check | Screenshots and records |
| --- | --- |
| Kubernetes | [Pods, Services and PVC](evidence/00-cluster.png), [health checks, ConfigMap and Secrets](evidence/verify.png) |
| Browser and storage | [Menu](evidence/01-menu.png), [order confirmation](evidence/02-order.png), [saved SQL results](evidence/persistence.png) |
| Monitoring | [Actuator](evidence/03-metrics.png), [target UP](evidence/04-target.png), [Grafana dashboard](evidence/08-dashboard.png) |
| PromQL | [Request rate](evidence/05-rate.png), [p95 latency](evidence/06-latency.png), [5xx rate](evidence/07-errors.png) |
| Alert | [Normal](evidence/alert-normal.png), [Pending](evidence/alert-pending.png), [Firing](evidence/alert-firing.png), [Recovered](evidence/alert-recovered.png) |
| Grafana in Chrome | [Full test and recovery interval](evidence/dashboard-range.png), [rule configuration](evidence/grafana-rule.png), [state history](evidence/grafana-history.png) |

The [recorded interval](http://127.0.0.1:13000/d/food-performance/food-ordering-application-performance?orgId=1&from=1797582540000&to=1797583200000) spans 13:59 to 14:10 IST on 18 December 2026. This link requires the original cluster and retained samples. The [rule history](http://127.0.0.1:13000/alerting/grafana/food-latency/view?tab=history) shows the transition from Pending to Alerting exactly 120 seconds later. The screenshots preserve both views after local history expires.

The Prometheus graph axes show UTC. Grafana shows IST. The terminal checks were captured after disabling the test routes. The new backend Pod had fresh counters and no matching 5xx series. The earlier graphs and JSON preserve the controlled test.

## Run the published images

Use PowerShell from the repository root with Docker Desktop in Linux container mode, Minikube, kubectl and a default StorageClass. The verification scripts use Python 3.10+ with the standard library. Start Docker Desktop and run the following on a fresh lab cluster.

```powershell
minikube start --driver=docker
kubectl config current-context
kubectl get storageclass
./scripts/init-credentials.ps1
kubectl apply -k k8s
./scripts/monitoring.ps1
kubectl -n food-ordering rollout status deploy/mysql --timeout=10m
kubectl -n food-ordering rollout status deploy/backend --timeout=10m
kubectl -n food-ordering rollout status deploy/frontend --timeout=10m
kubectl -n food-ordering rollout status deploy/prometheus --timeout=10m
kubectl -n food-ordering rollout status deploy/grafana --timeout=10m
kubectl -n food-ordering get pods,svc,pvc
./scripts/forward.ps1
```

The two Kustomize entry points serve different purposes. `k8s/` creates the application and namespace. The root config provisions monitoring after the script creates a Grafana Secret. The application Secret generator reads the ignored file `k8s/credentials.env`. Keep it with the initialized PVC. Losing or changing the file does not reset accounts in an existing MySQL volume. Do not commit local credentials or share rendered Secret data.

### Local URLs

| Resource | Address |
| --- | --- |
| Campus Eats | http://127.0.0.1:18080/ |
| Menu and orders | GET http://127.0.0.1:18080/api/menu and POST http://127.0.0.1:18080/api/orders |
| Backend health | http://127.0.0.1:18081/health |
| Micrometer metrics | http://127.0.0.1:18081/actuator/prometheus |
| Prometheus | [Targets](http://127.0.0.1:19090/targets) and [queries](http://127.0.0.1:19090/graph) |
| Grafana | [Dashboard](http://127.0.0.1:13000/d/food-performance/food-ordering-application-performance) and [alert](http://127.0.0.1:13000/alerting/grafana/food-latency/view) |

The frontend Service also exposes NodePort 30180. Run `minikube service frontend -n food-ordering --url` for a driver-specific URL. The table uses loopback forwards because Minikube's Docker network on Windows may not route from the host. Keep the cluster and forwards running. The helper prints kubectl PIDs. Stop only those PIDs with `Stop-Process -Id <PID>` when finished. If a Pod changes, run the helper again for that service.

Log in as `admin` with the password from this command in a private terminal. Do not include it in screenshots.

```powershell
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String((kubectl -n food-ordering get secret grafana-admin -o jsonpath='{.data.password}')))
```

## Q1. Build and verify

The [Angular image](https://hub.docker.com/r/vishalprajapati214/food-ui) uses Node and Nginx stages. The [API image](https://hub.docker.com/r/vishalprajapati214/food-api) uses Maven with Java 17 and a non-root JRE runtime. Published image digests are in [images.txt](evidence/images.txt). To publish a new build, choose your own Docker Hub account and fresh tag, then update the two Deployment image fields.

```powershell
docker login
docker build -t vishalprajapati214/food-ui:set-b-v1 frontend
docker build -t vishalprajapati214/food-api:set-b-v1 backend
docker push vishalprajapati214/food-ui:set-b-v1
docker push vishalprajapati214/food-api:set-b-v1
```

| Workload | CPU request / limit | RAM request / limit | Connectivity |
| --- | --- | --- | --- |
| frontend | 25m / 250m | 32 / 96 MiB | NodePort 30180 to port 80 |
| backend | 200m / 1 core | 256 / 512 MiB | ClusterIP 8080, startup, readiness and liveness at `/health` |
| mysql | 100m / 1 core | 256 / 768 MiB | ClusterIP 3306, 1 GiB ReadWriteOnce PVC |

The ConfigMap provides `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_NAME=food` and `APP_PORT=8080`. The backend receives only the application user and password from the Secret. MySQL mounts `mysql-data` at `/var/lib/mysql` with a Recreate strategy. The startup script creates the order table if absent.

Open Campus Eats and click **Place demo order** once. The page displays the saved order ID. Alternatively, exercise the same Nginx route from PowerShell.

```powershell
$base = 'http://127.0.0.1:18080'
$menu = Invoke-RestMethod "$base/api/menu"
$body = @{items=@($menu[0])} | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Post -Uri "$base/api/orders" -ContentType 'application/json' -Body $body
```

A valid order returns HTTP 201. Inspect the [request and response](evidence/order.json) and [matching MySQL rows before and after a Pod replacement](evidence/persistence.txt). For an optional persistence test on an isolated lab, run `kubectl -n food-ordering rollout restart deploy/mysql`, wait for its rollout and compare the stored ID. This briefly interrupts writes.

## Q2. Observe the same application

[Prometheus configuration](prometheus/prometheus.yml) scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 10 seconds. Wait for at least two scrapes and run `python scripts/verify.py`. The dashboard **Food Ordering Application Performance** is loaded from [JSON](grafana/dashboard.json) using the [Prometheus data source](grafana/datasource.yaml).

### Request rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

The five-minute average combines all HTTP request counters in requests per second, including probes, menu calls, orders and scrapes.

### 95th percentile HTTP latency

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

The sum preserves the upper-bound label `le`. Prometheus estimates the duration in seconds below which 95% of requests completed. Micrometer publishes cumulative buckets, including a boundary at one second.

### Server error rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

The status matcher selects 500 through 599. The result is errors per second, not an error percentage. The raw query may be empty before a 5xx series exists. The dashboard adds `or vector(0)` for display. The fourth panel uses `up{job="food-ordering-spring"}` to show scrape reachability. This cluster has no kube-state-metrics. Use `kubectl get pods -n food-ordering` for readiness.

### Controlled alert test

[Grafana provisioning](grafana/alert.yaml) evaluates every 20 seconds. The expression returns p95 only at 0.5 requests/s or more. Otherwise it returns zero. The background probe and scrape traffic alone is normally below that threshold. A value strictly above 1 second must persist for 2 minutes. No external delivery is required.

```powershell
kubectl -n food-ordering set env deploy/backend DEMO_ENABLED=true
kubectl -n food-ordering rollout status deploy/backend
./scripts/forward.ps1 -Service backend
python scripts/demo.py
```

The script runs for 210 seconds with three slow workers, menu traffic and occasional deliberate HTTP 503s. The internal routes are disabled by default and Nginx blocks them. During the test, watch the alert change from Normal to Pending to Firing. The five-minute rate window can retain elevated values for several minutes after the traffic stops. Restore the ordinary backend after the test.

```powershell
kubectl -n food-ordering set env deploy/backend DEMO_ENABLED-
kubectl -n food-ordering rollout status deploy/backend
./scripts/forward.ps1 -Service backend
```

Prometheus history and Grafana's local state are ephemeral in this lab. Kustomize reloads the provisioned dashboard, data source and rule on a fresh rollout. Only MySQL requires persistent data. The [live query results](evidence/queries.json), [target status](evidence/targets.json), [rule export](evidence/alert-export.json) and screenshots preserve the observed run.
