# Deployment and Monitoring of an Online Food Ordering System on Kubernetes

SSED (AI316B) | End Semester Examination | Set B

Student name and university roll number: **awaiting student details**.

Fork: https://github.com/1kunalsahu/SSED-ESE-Set-B  
Upstream: https://github.com/atindeRR/SSED-ESE-Set-B  
Pull request: https://github.com/atindeRR/SSED-ESE-Set-B/pull/149

Public container repositories:

- Frontend: https://hub.docker.com/r/kunal1sahu/food-frontend/tags
- Backend: https://hub.docker.com/r/kunal1sahu/food-backend/tags
- Published tags for both images: `1.0.0` and `latest`.

The supplied Campus Eats Angular frontend and Spring Boot backend are preserved and extended with item selection, deployment configuration, monitoring, and reproducible verification. The API acknowledges demo orders; it does not persist orders. MySQL connectivity and storage persistence are verified separately.

## Verification status

Implementation and verification are in progress. A manifest or script is not proof of a running deployment. See [requirement mapping](docs/requirement-checklist.md), [original examination](docs/examination-original.md), and the executed evidence under [docs/evidence](docs/evidence/). Final results and URLs will be recorded only after execution.

## Architecture

```mermaid
flowchart LR
    Browser -->|localhost:8080 / NodePort| Nginx[Angular + Nginx]
    Nginx -->|same-origin /api and /health| Backend[Spring Boot: two pods]
    Backend -->|Service DNS / JDBC| MySQL
    MySQL --> PVC[1 GiB persistent volume]
    Prometheus -->|pod discovery: each backend pod| Backend
    Prometheus --> KSM[kube-state-metrics]
    Grafana --> Prometheus
    Grafana --> Alert[P95 above 1s for 2 minutes]
```

## Stack and structure

Angular 18.2 / Node 22 build stage; unprivileged Nginx; Java 17 / Spring Boot 3.3.5; MySQL 8.4; Kubernetes; Prometheus 3.5.0; Grafana 12.1.1; kube-state-metrics 2.16.0.

| Directory | Contents |
|---|---|
| frontend | Supplied Angular app, Dockerfile, Nginx proxy |
| backend | Supplied Spring Boot API, metrics, tests, Dockerfile |
| k8s | Application namespace, deployments, Services, PVC, configuration |
| monitoring | Prometheus, RBAC, Grafana provisioning, dashboard JSON, alert |
| prometheus | Copy of the Kubernetes Prometheus scrape configuration |
| scripts | Build, deploy, traffic, persistence, verification and evidence |
| docs | Original paper, marking checklist, real evidence, screenshots, reports |

## Prerequisites

Docker Desktop running Linux containers, Git, PowerShell, kubectl and Kind. Maven and a host Node installation are unnecessary for image builds. Allow approximately 8 GiB of Docker memory for the local stack. Registry push requires your own authenticated Docker Hub account.

All scripts explicitly select the `kind-food-ordering` context unless overridden. Check your context before applying to another cluster.

## Build, tag and push

```powershell
# Lockfile is committed; npm ci runs in the Node 22 build stage.
./scripts/build.ps1

# Authenticate interactively; never put a token in Git or command logs.
docker login
./scripts/build.ps1 -RegistryUser YOUR_DOCKER_HUB_USERNAME -Version 1.0.0 -Push

docker image inspect food-frontend:1.0.0 food-backend:1.0.0
```

The frontend copies Angular's actual `dist/food-ui/browser` output into Nginx. Nginx and Java run without root. Runtime images exclude build tools. Builds target the local Linux architecture; optional multi-platform pushes require a configured Buildx builder.

## Create the cluster and deploy

```powershell
./.tools/kind.exe create cluster --name food-ordering --config kind-config.yaml
docker pull mysql:8.4
docker pull prom/prometheus:v3.5.0
docker pull grafana/grafana:12.1.1
docker pull registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.16.0
./scripts/load-images.ps1
./scripts/deploy.ps1
./scripts/capture-output.ps1
```

For browser evidence and the report, install the tooling outside application dependencies:

```powershell
npm install --prefix .tools/report --ignore-scripts playwright@1.58.2
node scripts/screenshots.cjs
# Set these to your actual details and recorded submission URLs first.
$env:STUDENT_NAME='YOUR FULL NAME'
$env:ROLL_NUMBER='YOUR ROLL NUMBER'
$env:DOCKER_USER='YOUR DOCKER HUB USERNAME'
$env:PR_URL='YOUR ACTUAL PULL REQUEST URL'
node scripts/report.cjs
# Install pymupdf into an isolated Python environment, then:
./.venv/Scripts/python.exe scripts/render-report.py docs/report/YOUR_REPORT.pdf
```

The report generator requires real verification and order response files and refuses to invent student identity. Review every rendered PDF page before submission. Screenshots require the live deployment and Edge; no evidence image is synthesized.

If Kind is installed globally, replace `./.tools/kind.exe` with `kind`.

For images already pushed to Docker Hub:

```powershell
./scripts/deploy.ps1 -Context YOUR_CONTEXT -RegistryUser YOUR_DOCKER_HUB_USERNAME
```

The deployment script creates cryptographically random MySQL and Grafana credentials once, through stdin to kubectl. It preserves an existing Secret so re-deployment does not invalidate the database password. No generated credentials are written to the repository. The Secret has keys `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_PASSWORD`, and `GF_SECURITY_ADMIN_PASSWORD`.

The ConfigMap sets MySQL database/user `food`, port 8080, and JDBC URL `jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?allowPublicKeyRetrieval=true&useSSL=false`. These local demo JDBC settings assume a trusted in-cluster network. The password comes from the Secret.

MySQL mounts a 1 GiB PVC and uses Recreate to avoid concurrent writers. Backend startup probes allow five minutes, and Hikari allows startup connection retries. The required liveness/readiness endpoint `/health` executes `SELECT 1`; a prolonged database outage can therefore restart backend pods. Orders retain the starter's demonstration semantics.

## Local URLs

With the supplied Kind port mappings, these are the intended URLs; availability must be confirmed by executed checks:

- Application: http://localhost:8080
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000

These URLs are accessible on this computer only. They are not public hosting URLs. On other clusters, use NodePorts or independent terminals:

```powershell
kubectl --context YOUR_CONTEXT -n food-ordering port-forward svc/frontend 8080:80
kubectl --context YOUR_CONTEXT -n food-ordering port-forward svc/prometheus 9090:9090
kubectl --context YOUR_CONTEXT -n food-ordering port-forward svc/grafana 3000:3000
```

Ingress is optional and excluded from the default Kustomization. If an nginx Ingress controller is installed, apply `k8s/07-ingress.yaml` and map `food.local` to its reachable address.

Grafana username is `admin`. Retrieve its password privately without saving or photographing it:

```powershell
$encoded = kubectl --context kind-food-ordering -n food-ordering get secret food-secrets -o jsonpath='{.data.GF_SECURITY_ADMIN_PASSWORD}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($encoded))
Remove-Variable encoded
```

## API verification

```powershell
Invoke-RestMethod http://localhost:8080/api/menu
$body = @{items=@(@{id=1;name='Margherita Pizza';price=249})} | ConvertTo-Json -Depth 5
Invoke-RestMethod http://localhost:8080/api/orders -Method Post -ContentType application/json -Body $body
Invoke-RestMethod http://localhost:8080/health
Invoke-WebRequest http://localhost:8080/actuator/prometheus -UseBasicParsing
```

Use Select item on one or more menu cards, then Place demo order. A successful response contains `message`, `orderId` starting with `FOOD-`, and the submitted `items`. This is a demo acknowledgement, not a payment or durable order transaction.

## Prometheus and queries

Prometheus discovers each backend pod's named `http` port, scoped to the food-ordering namespace with read-only namespace RBAC. Two replicas produce two separate targets rather than a load-balanced Service scrape.

The exact examination queries are:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Total observed HTTP requests per second over a rolling five-minute window.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Estimated P95 latency in seconds, using aggregated histogram bucket rates. Histograms include a bucket at exactly one second.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Server-error responses per second. If there has never been a 5xx response, the exact query can return an empty vector. The dashboard uses `or vector(0)` to display zero in that case.

The provisioned panels and alert restrict metrics to `job="food-ordering-spring",uri=~"/api/.*"` to exclude probes and metrics scrapes. The exact paper queries are also run and saved separately by the verification script.

```powershell
./scripts/traffic.ps1 -Seconds 360
./scripts/verify.ps1
```

## Grafana dashboard and alert

The exact dashboard name is **Food Ordering Application Performance**. The committed [dashboard JSON](monitoring/dashboard.json) provisions HTTP Request Rate (req/s), P95 HTTP Response Latency (seconds), HTTP 5xx Response Rate (req/s), and Backend Pod Readiness (pod count). The final panel uses kube-state-metrics, with permissions limited to namespace pods.

[Alert provisioning](monitoring/alerts.yaml) defines **High Food Ordering API Latency**, evaluated every 15 seconds. P95 must exceed 1 second and traffic must exceed 0.1 API requests/second continuously for two minutes. No data evaluates to Normal; datasource execution errors are reported as Error.

To reproduce the controlled demonstration:

1. Generate normal traffic and capture the Normal alert state.
2. Run the demonstration script in one terminal.
3. During slow traffic, capture Pending and Firing from Grafana and save API states from another terminal.
4. After the script restores `DEMO_SLOW_ENABLED=false`, allow at least six minutes of normal traffic for the five-minute histogram window to recover.
5. Capture Recovery and run verification again to confirm the demo endpoint returns 404.

```powershell
./scripts/alert-state.ps1 -Label normal
./scripts/demo-alert.ps1
# In a separate terminal at the observed state:
./scripts/alert-state.ps1 -Label pending
./scripts/alert-state.ps1 -Label firing
./scripts/alert-state.ps1 -Label recovered
```

The slow endpoint sleeps for 1.5 seconds and is registered only with explicit demo opt-in. The script disables it in a finally block. Neither the 1-second threshold nor the two-minute duration changes. An abrupt process termination may prevent cleanup: explicitly run `kubectl --context kind-food-ordering -n food-ordering set env deployment/backend DEMO_SLOW_ENABLED=false` if needed.

## Automated verification and evidence

```powershell
./scripts/persistence.ps1
./scripts/traffic.ps1 -Seconds 360
./scripts/verify.ps1
./scripts/capture-output.ps1
```

The persistence script writes a unique marker to MySQL, replaces the MySQL pod, and reads the same marker from the new pod. The verification script checks nodes, deployments, PVC, services, menu, actual demo order response, database health, histograms, disabled demo endpoint, per-pod targets, all three PromQL queries, readiness metrics, Grafana health/data source/dashboard/alert. It writes executed PASS/FAIL counts and JSON evidence. Build logs and six backend unit tests are separate evidence.

Never treat a skipped or unexecuted requirement as passed. Screenshots are collected only from real running pages. Command output is used where terminal screenshots are unavailable.

## Troubleshooting

- Docker pipe unavailable: start Docker Desktop and use Linux containers.
- ImagePullBackOff: check image tags, registry access, and load local images into this exact Kind cluster.
- Kind import reports a missing content digest: use scripts/load-images.ps1 to export only linux/amd64. Docker 29's multi-platform image store can otherwise reference platform content that has not been downloaded locally.
- Pending PVC: inspect the cluster's default StorageClass and PVC events.
- Backend starting: inspect MySQL readiness, Secret keys, JDBC Service DNS and backend logs. Do not delete the database Secret on an existing initialized PVC.
- Nginx 502: wait for backend readiness and inspect backend Service endpoints.
- Prometheus missing targets: inspect pod labels, named port, namespace discovery RBAC and Prometheus logs.
- P95 NaN or empty rate: generate traffic for several scrape intervals; a full five-minute traffic history gives clearer charts.
- Grafana provisioning failure: inspect Grafana logs and the provisioned alert model.
- Port occupied: change Kind hostPort mappings before cluster creation or use port-forwarding on different host ports.

## Limitations and cleanup

The supplied Angular 18 dependency tree currently reports 62 npm audit findings, including four critical findings in build tooling. The audit JSON is retained in docs/evidence/frontend-audit.json. npm's recommended fixes require a major Angular migration; the supplied application version is retained for this examination deployment. The production frontend image contains only Nginx and compiled static assets, but this does not resolve framework advisories. Review dependency updates before using the project beyond the local demonstration.

Prometheus and Grafana use ephemeral storage; their runtime history resets when those pods are replaced, while dashboards, data source and alert are reproducible from Git. MySQL data survives pod replacement but deleting the Kind cluster deletes its local volumes. There is no payment processing, durable order storage, external notification contact point, or public hosting requirement.

```powershell
# Destructive: removes this application's resources and its database PVC.
kubectl --context kind-food-ordering delete namespace food-ordering
# Destructive: removes the dedicated local cluster and its volumes.
./.tools/kind.exe delete cluster --name food-ordering
```
