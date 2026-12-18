# Deployment and Monitoring of an Online Food Ordering System

**Sneha Sahu · 202401100400188 · SSED (AI316B) · ESE Set B**

[ssed_ese_sneha branch](https://github.com/188Sneha/SSED-ESE-Set-B/tree/ssed_ese_sneha) · [Current Set B instructions and marking scheme](EXAM.md) · [CI runs](https://github.com/188Sneha/SSED-ESE-Set-B/actions) · [Evidence](screenshots/)

Campus Eats serves a three-item menu. Angular sends the selected item to Spring Boot, which inserts a JSON record into MySQL before returning a demo order ID. The menu is static. Orders survive database pod replacement. [Pull request #12](https://github.com/atindeRR/SSED-ESE-Set-B/pull/12) targets atindeRR/master.

```mermaid
flowchart LR
  Browser -->|18081 via port-forward| N[Angular / Nginx NodePort]
  N -->|/api and /health| B[Spring Boot 3.3.5 / Java 17]
  B -->|JDBC 3306| M[MySQL 8.4]
  M --> V[1 Gi PVC]
  P[Prometheus] -->|GET /actuator/prometheus every 10 s| B
  G[Grafana 11.5.2] -->|PromQL| P
```

## Reproduce the deployment

Use Docker, Git, kubectl with Kustomize, a local cluster with a default StorageClass, and Bash with openssl, envsubst, curl and jq. PowerShell 7 is used for the optional simulation. Check the active context before deploying. The verified cluster was Kind on Docker Desktop with Kubernetes 1.32.2. For a new cluster use `kind create cluster --name ssed-ese-sneha`.

Fork [Set B](https://github.com/atindeRR/SSED-ESE-Set-B) once with GitHub CLI. To reproduce this completed version, use the existing fork below.

```bash
# Initial fork only: gh repo fork atindeRR/SSED-ESE-Set-B --clone=false
git clone -b ssed_ese_sneha https://github.com/188Sneha/SSED-ESE-Set-B.git ssed_ese_sneha
cd ssed_ese_sneha
git remote add upstream https://github.com/atindeRR/SSED-ESE-Set-B.git
git remote -v
kubectl config current-context
bash scripts/deploy.sh
```

The deploy script renders the Secret template once using random passwords. Do not apply the placeholder file directly. The ConfigMap supplies DB_HOST, MYSQL_DATABASE and SERVER_PORT. Only MySQL receives the root password. The database uses /var/lib/mysql on a ReadWriteOnce claim. Keep the original Secret with the PVC because changing initialization variables will not reset existing users. JDBC settings assume a trusted local lab network.

MySQL starts first. Spring initializes the table on startup. Kubernetes retries failed starts and checks /health for startup, readiness and liveness. Both web tiers have resource requests and limits. Short service names resolve inside food-ordering. Browser requests stay on the same origin.

### Images

[Angular 18 / Nginx](https://hub.docker.com/r/ssahu9260/ssed_ese_sneha_frontend/tags) and [Spring Boot](https://hub.docker.com/r/ssahu9260/ssed_ese_sneha_backend/tags) were built, pushed and pulled. [Digest evidence](screenshots/03_docker_registry.txt). To rebuild and publish as the image owner, run the following. Use a fresh tag and update the manifests for later releases.

```bash
docker login
for tier in frontend backend; do
  image="ssahu9260/ssed_ese_sneha_${tier}:v1.0.0"
  docker build -t "$image" "$tier"
  docker push "$image"
  docker pull "$image"
done
```

### Access and test

Run each forward in a separate terminal. These URLs require a running cluster and active forwards. NodePort was 31621 during verification and is allocated dynamically.

```bash
kubectl -n food-ordering port-forward svc/ssed-ese-sneha-frontend 18081:80
kubectl -n food-ordering port-forward svc/ssed-ese-sneha-backend 18080:8080
kubectl -n food-ordering port-forward svc/ssed-ese-sneha-prometheus 9090:9090
kubectl -n food-ordering port-forward svc/ssed-ese-sneha-grafana 3000:3000
```

Open [Campus Eats](http://127.0.0.1:18081), click **Place demo order** and look for a FOOD- ID. The test below also writes a demo order.

```bash
bash scripts/verify.sh
curl -fsS http://127.0.0.1:18080/actuator/prometheus | grep http_server_requests_seconds_bucket | head
bash scripts/generate-traffic.sh 400
```

The script checks GET /health, GET /api/menu and POST /api/orders with `{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}` using the first returned item. To verify persistence, run the SELECT before and after this lab-only restart.

```bash
orders() {
  kubectl -n food-ordering exec deploy/ssed-ese-sneha-mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -ufood food -e "SELECT * FROM demo_orders"'
}
orders
kubectl -n food-ordering rollout restart deploy/ssed-ese-sneha-mysql
kubectl -n food-ordering rollout status deploy/ssed-ese-sneha-mysql
orders
```

## Monitoring and interpretation

The deployment runs `kubectl apply -k monitoring`. Kustomize packages Prometheus settings, Grafana provisioning files and the dashboard as ConfigMaps. [Targets](http://127.0.0.1:9090/targets) should show ssed-ese-sneha-backend UP on port 8080. Actuator and Micrometer publish status labels and cumulative histogram buckets. Run the following in [Prometheus](http://127.0.0.1:9090/graph) after at least two scrapes.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
Requests per second over five minutes measure load, including probes and scrapes. Compare with latency when traffic increases. Sample result was 1.484 requests/s.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```
The estimated 95th percentile was 0.0244 seconds. About 95% of requests completed within that time. Grouping by le preserves bucket boundaries. A rising tail can reveal slow requests hidden by an average.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
Server errors per second indicate failed requests. An increase warrants checking backend logs. No matching series existed during the sample. The dashboard adds a zero fallback based on up for display when this series is absent. Check availability alongside it.

### Grafana and alerts

Open [Food Ordering Application Performance](http://127.0.0.1:3000/d/food-performance/food). Use admin and retrieve the password privately with the command below. Never include it in screenshots.

```bash
kubectl -n food-ordering get secret ssed-ese-sneha-secret -o jsonpath='{.data.ADMIN_PASSWORD}' | base64 -d
```

Provisioning sets Prometheus UID foodprom. For manual import on another Grafana instance, configure that UID and choose Dashboards → New → Import, then upload [the JSON](monitoring/grafana/food-ordering-dashboard.json). The fourth panel uses backend scrape availability because the cluster lacks kube-state-metrics. A value of 1 means a successful scrape. It cannot establish individual pod readiness. Monitoring history is ephemeral.

[High Backend P95 Latency](http://127.0.0.1:3000/alerting/grafana/food-p95/view) evaluates every 30 seconds. P95 must exceed one second at a minimum of one request per second for two consecutive minutes. No data maps to OK to avoid idle alerts. Evaluation failures map to Error. Check the target separately for outages.

With Grafana forwarded, run `./scripts/simulate.ps1` in PowerShell. It creates a separate Simulation group with a copy of the rule and fixed inputs of 1.5 seconds and 3 requests/s. Watch Alerting → Alert rules for Pending then Firing after at least two minutes. Run `./scripts/simulate.ps1 -Cleanup` to remove the test group. No live latency is injected. The recorded test was cleaned up.

## Verification and troubleshooting

[Evidence 01–18](screenshots/) includes command outputs, API results, browser captures, and the same order ID [before](screenshots/before-restart.txt) and [after](screenshots/after-restart.txt) MySQL replacement. [Dashboard](screenshots/15_grafana_dashboard.png) · [Pending](screenshots/pending.png) · [Firing](screenshots/17_grafana_alert_status.png) · [First passing build](https://github.com/188Sneha/SSED-ESE-Set-B/actions/runs/50255478453). The starter included no unit tests, lint scripts or Actions workflows. CI runs Maven verify, Angular production compilation, both image builds, kubeconform, promtool and a panel count check.

If a pod stalls, inspect `kubectl -n food-ordering get events --sort-by=.lastTimestamp`, `kubectl -n food-ordering describe pod POD` and `kubectl -n food-ordering logs deploy/ssed-ese-sneha-backend`. Check the default StorageClass for a Pending claim. Check MySQL readiness and credentials for JDBC errors. Restart forwards after pod replacement. Port 8080 was occupied locally, so the frontend uses 18081. For blank graphs, check Targets and generate traffic.

Stop forwards with Ctrl+C. Only when finished and willing to discard orders, run `kubectl delete namespace food-ordering`. This removes the database claim and other resources in that namespace.
