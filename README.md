# Campus Eats | SSED ESE Set B

**Ity Gaur** · University roll number **202401100400101** · AI316B

## Submission files

Open the [offline evidence gallery](evidence/index.html) after extracting the ZIP. The [deployment screenshot](evidence/cluster.png) shows [live kubectl output](evidence/cluster.txt) captured after restart. Run `node deployment-proof.cjs` in SetB to refresh it.

| Deliverable | Files |
|---|---|
| Application source | [Angular](frontend/src/) · [Spring Boot](backend/src/) |
| Dockerfiles | [Frontend](frontend/Dockerfile) · [Backend](backend/Dockerfile) |
| Kubernetes manifests | [Application](k8s/) · [Monitoring](monitoring/) |
| Monitoring configuration | [Prometheus](prometheus/prometheus.yml) · [Grafana](grafana/) |
| Dashboard export | [JSON from the running Grafana instance](evidence/dashboard-export.json) |
| Deployment and monitoring evidence | [Screenshots, logs and API responses](evidence/) |

Angular 18 → Nginx → Spring Boot 3.3.5 → MySQL 8.4, deployed in `food-ordering` on a single K3s node. The [original paper and marking schemes](QUESTION-PAPER.md) are preserved.

## Open the local deployment

| Service | Link | Access |
|---|---|---|
| Campus Eats | [Menu](http://127.0.0.1:18081/) · [API](http://127.0.0.1:18081/api/menu) · [Health](http://127.0.0.1:18081/health) | NodePort 30080 |
| Prometheus | [Targets](http://127.0.0.1:19090/targets) · [Queries](http://127.0.0.1:19090/graph) | NodePort 30090 |
| Grafana | [Dashboard](http://127.0.0.1:13000/d/food-performance/food-ordering-application-performance) · [Alert](http://127.0.0.1:13000/alerting/grafana/food-p95/view) | NodePort 30300 |

These URLs work on the demonstration computer. Start PowerShell in the project folder. Use the dedicated WSL distribution, which keeps the Docker engine, Kubernetes state and volumes on D. **Keep the ignored `.local/SetB` directory intact. It contains the registered Linux disk.** The unrelated Docker Desktop projects and VirtualBox guests are separate.

```powershell
wsl.exe -d SetB --exec sh engine.sh
wsl.exe -d SetB --exec sh ports.sh
wsl.exe -d SetB --exec docker exec setb-k3s kubectl -n food-ordering get pods,svc,pvc
```

Grafana uses the account `admin`. Retrieve its generated password privately in PowerShell. Keep it out of screenshots and commits.

```powershell
$b64 = wsl.exe -d SetB --exec docker exec setb-k3s kubectl -n food-ordering get secret grafana-auth -o 'jsonpath={.data.password}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($b64))
```

## Q1 · Build and deploy

For a fresh installation use an isolated Alpine 3.22 WSL2 environment with Docker, Buildx, iptables-legacy, socat, Node.js, Chromium and Noto fonts. Other Linux Docker hosts can use the same shell scripts with a dedicated Docker daemon. K3s requires privileged nested containers. Run these commands in the repository root in that Linux environment. The browser tests use Playwright Core 1.55.0 and the system Chromium binary.

```sh
apk add docker docker-cli-buildx iptables-legacy socat nodejs npm chromium font-noto
npm install --prefix .local --ignore-scripts playwright-core@1.55.0
sh engine.sh
sh ports.sh
docker exec setb-k3s kubectl wait --for=condition=Ready node --all --timeout=180s
# Optional if Docker Hub rate-limits Node or MySQL
# sh mirror.sh
sh q1.sh
node verify.cjs
sh proof.sh > evidence/persistence.txt
```

The [backend build](backend/Dockerfile) packages the Java 17 API with Maven and runs the JAR as an unprivileged user. The [frontend build](frontend/Dockerfile) uses a locked npm install and copies the Angular production output to unprivileged Nginx. The local tags are `setb/backend:1.0` and `setb/frontend:1.0`. The script imports both through `docker save | ctr images import` and reuses local images when present. Set `REBUILD=1` before running `sh q1.sh` to rebuild, then restart both application deployments for updated tags.

### Public Docker Hub images

[Frontend](https://hub.docker.com/r/itygaur23/ssed-set-b-frontend/tags) · [Backend](https://hub.docker.com/r/itygaur23/ssed-set-b-backend/tags) · [Verified digests](evidence/docker-hub.json)

```sh
docker pull itygaur23/ssed-set-b-frontend:1.0
docker pull itygaur23/ssed-set-b-backend:1.0
docker tag itygaur23/ssed-set-b-frontend:1.0 setb/frontend:1.0
docker tag itygaur23/ssed-set-b-backend:1.0 setb/backend:1.0
sh q1.sh
```

On a fresh Linux amd64 node, use these commands in place of the local build step after starting K3s. The local aliases match the manifests. Both published images have the same filesystem layers as the tested deployment and identify Ity Gaur in the OCI author label.

The [manifests](k8s/) use a ConfigMap for DNS, schema and port. The script renders the Secret template once with distinct random passwords and reuses it. Apply via the script to avoid literal placeholders. MySQL and the API use ClusterIP Services. A 1 Gi ReadWriteOnce PVC and Recreate strategy protect the MySQL data during pod replacement. The database connection uses local lab networking without TLS. Both app containers have CPU and memory requests and limits. Spring startup, liveness and readiness probes use `/health`. This endpoint reports process health. The order test separately checks database writes.

### Verification

- [Build logs](evidence/backend-build.txt) and [Angular compilation](evidence/frontend-build.txt) show the tags. [Rollout](evidence/rollout.txt) shows three Ready pods and a Bound PVC.
- The [menu](evidence/menu.png) displays three dishes. Clicking the first button returned [HTTP 200](evidence/order.json) with [a visible order ID](evidence/order.png).
- [The persistence test](evidence/persistence.txt) found the same [pizza order](evidence/persistence-order.json) before and after MySQL pod replacement. The browser and persistence tests placed separate orders.
- Manual test from PowerShell follows.

```powershell
$menu = Invoke-RestMethod http://127.0.0.1:18081/api/menu
$body = @{items=@($menu[0])} | ConvertTo-Json -Depth 4
Invoke-RestMethod http://127.0.0.1:18081/api/orders -Method Post -ContentType application/json -Body $body
```

## Q2 · Monitoring the same deployment

Run the following from the same Linux shell after Q1. The monitoring pods use local ephemeral data. The ConfigMaps reprovision the dashboard and rule when pods are replaced. An empty time range after restart needs fresh samples.

```sh
sh q2.sh
docker exec setb-k3s kubectl -n food-ordering exec deploy/frontend -- wget -qO- http://backend:8080/actuator/prometheus
wget -qO- http://127.0.0.1:19090/api/v1/targets
```

[Actuator and Micrometer](backend/pom.xml) expose [HTTP histogram buckets](evidence/metrics.txt). [Prometheus](prometheus/prometheus.yml) scrapes the backend Service DNS name every 10 seconds. The [target screenshot](evidence/targets.png) and [API result](evidence/targets.json) show UP. [All five pods](evidence/monitoring.txt) were Ready.

### PromQL results during controlled traffic

These five-minute queries cover all instrumented HTTP routes, including probes. Values vary slightly between the API captures and browser refreshes.

```promql
sum(rate(http_server_requests_seconds_count[5m]))

histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))

sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

| Query | API sample | Interpretation |
|---|---:|---|
| [Request rate](evidence/query-1.png) | [0.499 req/s](evidence/query-1.json) | Sum of per-second counter increases across routes and statuses. |
| [p95](evidence/query-2.png) | [1.760 s](evidence/query-2.json) | Estimated 95th percentile after combining bucket rates by upper bound. Interpolation can exceed the injected 1.6 s delay. |
| [5xx rate](evidence/query-3.png) | [0.003764 req/s](evidence/query-3.json) | Per-second rate of responses with a three-digit 5xx status. |

### Grafana and alert demonstration

[Food Ordering Application Performance](evidence/dashboard.png) uses the [provisioned data source](grafana/source.yaml). [Live dashboard export](evidence/dashboard-export.json) and [provisioning JSON](grafana/dashboard.json) are included. The error panel falls back to zero when no 5xx series exists. Without kube-state-metrics, the fourth panel uses `up{job="food-ordering-spring"}` for scrape availability. Kubernetes readiness is recorded separately.

The [rule](grafana/alert.yaml) evaluates every 10 seconds. It requires p95 above one second for two continuous minutes and at least 0.1 API requests/s over five minutes. A Boolean multiplier suppresses low traffic and excludes probe-only traffic from the minimum. Missing data maps to OK. Execution errors remain visible.

1. Run `sh exercise.sh` in the dedicated lab. A temporary MySQL trigger rejects two marked orders and delays only orders containing the test marker. The first failure initializes the 5xx counter and the second produces a measurable increase. The script drops the trigger on exit.
2. In another shell run `node verify.cjs monitor` after about 90 seconds. The script captures live Prometheus and Grafana results and waits for the alert. Repeating it overwrites the matching evidence files.
3. On 18 December 2026 the alert entered [Pending at 08:58:30 UTC](evidence/alert-pending.json) and [Firing at 09:00:30 UTC](evidence/alert-firing.json). The [screenshot](evidence/alert.png) shows 1.75102 seconds and the threshold. See the [live rule export](evidence/rule.json). The [test log](evidence/controlled-test.txt) records two intentional errors and 151 delayed orders. MySQL reported zero matching triggers after cleanup. Allow the five-minute window to clear after the exercise.

## Submission status

[GitHub fork](https://github.com/ItyGaur/SSED-ESE-Set-B) · [PR draft](PR-DRAFT.md). Both Docker images are public. The Moodle submission requires the fork URL, the pull request URL, source files and deployment evidence.
