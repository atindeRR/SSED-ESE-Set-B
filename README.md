# Campus Eats | Set B

[Assignment fork](https://github.com/garvit-dev07/SSED-ESE-Set-B)

The original assessment is in ASSIGNMENT.md. Run commands in the project root.
Use Docker Desktop with Linux containers, kubectl, Kind and PowerShell.
The local lab uses disposable credentials in k8s/02-secret.yaml. Replace them privately before shared use. MySQL initializes users only on the first run with an empty volume.

## Verified deployment

[Pull request 47](https://github.com/atindeRR/SSED-ESE-Set-B/pull/47) | [Published-image test](https://github.com/garvit-dev07/SSED-ESE-Set-B/actions/runs/50268600777) | [Source build test](https://github.com/garvit-dev07/SSED-ESE-Set-B/actions/runs/50267953501)

The disposable GitHub Actions Kind cluster ran all five pods Ready and bound the 1 GiB claim. The backend restarted three times during startup before becoming ready. The [resource listing](evidence/resources.txt) records the final state. The CI cluster is removed after the run. Local URLs below require port forwarding.

[Demo order](evidence/order.png) | [Prometheus target](evidence/targets.png) | [Metrics](evidence/metrics.txt) | [Grafana dashboard](evidence/dashboard.png)

| Query | Sample result |
|---|---|
| [HTTP request rate](evidence/promql-0.png) | 0.202 requests/s |
| [p95 latency](evidence/promql-1.png) | 2.08 ms |
| [5xx rate](evidence/promql-2.png) | 0 errors/s |
| Backend scrape | 1 (UP) |

These samples cover a short smoke test. The [real alert](evidence/latency.png) stayed Normal. CI alone added a [simulated rule](evidence/simulation.png) with vector(1.5) and the same threshold and hold time. [Both rule states](evidence/alert-states.json) confirm healthy evaluations and a firing simulation. The normal deployment contains only the traffic-gated rule.

Published images are [tyagi12345/food-api:v1](https://hub.docker.com/r/tyagi12345/food-api) and [tyagi12345/food-ui:v1](https://hub.docker.com/r/tyagi12345/food-ui). The workflow pins the tested digests. To run those versions without rebuilding, use the pull and tag commands in [.github/workflows/test.yml](.github/workflows/test.yml) in place of the two build commands below.


## Build and deploy

```powershell
docker build -t food-ui:v1 frontend
docker build -t food-api:v1 backend
$env:KUBECONFIG = Join-Path (Resolve-Path ..) campus.config
# Skip creation if campus already exists. Use kind on PATH if installed globally.
..\kind.exe create cluster --name campus --kubeconfig $env:KUBECONFIG
.\deploy.ps1 -Kind (Resolve-Path ..\kind.exe).Path
kubectl -n food-ordering get pods,svc,pvc,ingress
```

Use kubectl apply -k . for configuration changes. Kustomize packages the files in grafana/ and prometheus/ as versioned ConfigMaps. With a reused image tag, reload the images and restart the frontend and backend deployments. The cluster needs a default storage class. Expect five ready deployments and a Bound mysql-data claim.

For Docker Hub, create public food-api and food-ui repositories. Run the following after successful builds. The target Docker Hub account is tyagi12345.

```powershell
docker login
foreach ($app in 'food-api','food-ui') {
  docker tag "${app}:v1" "tyagi12345/${app}:v1"
  docker push "tyagi12345/${app}:v1"
}
```

Target registry URLs are https://hub.docker.com/r/tyagi12345/food-ui and https://hub.docker.com/r/tyagi12345/food-api. To deploy from the registry, change image names in k8s/05-backend.yaml and k8s/06-frontend.yaml to the pushed tags and apply with kubectl apply -k .

## Verify

In separate terminals using the same KUBECONFIG, run one forward per service.

```powershell
kubectl -n food-ordering port-forward svc/frontend 8081:80
kubectl -n food-ordering port-forward svc/backend 8080:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
```

Open http://localhost:8081 and place a demo order. Nginx proxies /api to the backend. The response includes a FOOD- identifier after MySQL accepts the insert. NodePort is available on reachable nodes. Optional http://food.local needs an Ingress controller and local DNS pointing at it.

```powershell
$menu = Invoke-RestMethod http://localhost:8081/api/menu
$body = @{items=@($menu[0])} | ConvertTo-Json -Depth 4
Invoke-RestMethod http://localhost:8081/api/orders -Method Post -ContentType application/json -Body $body
Invoke-RestMethod http://localhost:8080/health
kubectl -n food-ordering exec deploy/mysql -- mysql -ufood -p food -e "SELECT id, created_at FROM orders LIMIT 10"
```

For automated checks, stop the manual forwards and run bash verify.sh on Linux with curl, jq and kubectl. Alternatively run Campus integration from GitHub Actions on the fork. Download campus-evidence for resources, sample responses, metrics, targets, query output and provisioned Grafana objects. Check workflow status before using the evidence.

## Monitoring

Inspect http://localhost:8080/actuator/prometheus and http://localhost:9090/targets after at least two 15-second scrapes. Open http://localhost:9090/graph and evaluate the following queries.

### HTTP requests per second

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Total requests per second over five minutes, including probes and scrapes.

### 95th percentile latency

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Estimated seconds below which 95% of requests complete, combining histogram buckets across routes.

### HTTP 5xx per second

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
```

Server errors per second. The fallback displays zero before any 5xx series exists. Check availability separately.

### Backend scrape availability

```promql
up{job="food-ordering-spring"}
```

One indicates a successful service scrape. Zero indicates failure. This is a service check because kube-state-metrics is absent.

Sign in at http://localhost:3000/d/campus with admin and GF_SECURITY_ADMIN_PASSWORD from the Secret. The dashboard export is grafana/dashboard.json. Monitoring history is ephemeral.

Under Alerting > Alert rules, inspect Food > Campus API. The rule evaluates every 30 seconds and requires p95 above one second continuously for two minutes. Below one request per second the expression returns zero. For an isolated simulation, temporarily replace the entire expr value in grafana/alert.yaml with vector(1.5), apply with kubectl apply -k . and wait for Grafana to restart. Reconnect the forward and capture Pending then Firing after two minutes. Restore the original expression, reapply and confirm Normal. Label simulation screenshots.

## Submission checklist

Capture ready pods, services, bound storage, menu and order confirmation, metrics, target UP, each query, dashboard and alert states. Include the real registry links, fork URL, PR URL, name, roll number and reachable deployment details. Localhost URLs require port forwarding. Submit the project and evidence on Moodle.

For a local application-only check use Copy-Item .env.example .env on first run and docker compose up --build. Stop port forwards first.



