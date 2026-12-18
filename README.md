# Campus Eats | Set B

Preeti Singh · 202401100400146 · CSE AIML (B)

[Question paper](docs/question-paper.md) · [Verification runs](https://github.com/preeti2428/SSED-ESE-Set-B/actions/workflows/verify.yml)

Angular runs behind Nginx, which proxies /api/ to Spring Boot on port 8080. The API stores each order in MySQL on a 1 Gi persistent volume. The browser never needs cluster DNS. Prometheus scrapes the same API every 15 seconds. Grafana provisions its data source, dashboard and alert from files in [grafana](grafana/).

## Verified results

[Run 50259201306](https://github.com/preeti2428/SSED-ESE-Set-B/actions/runs/50259201306) passed on a temporary Kind cluster. [All five pods were ready](evidence/cluster.txt) and mysql-data was Bound. Both [registry manifests](evidence/registry.txt) returned HTTP 200 to anonymous clients.

| Check | Recorded result |
| --- | --- |
| [Menu](evidence/menu.png) and [order confirmation](evidence/order.png) | The [browser response](evidence/order.json) and [MySQL row](evidence/orders.txt) share the same order ID. |
| [Actuator](evidence/metrics.txt) and [Prometheus target](evidence/targets.png) | The backend target was UP and exposed HTTP histogram buckets. |
| [Request rate](evidence/query-1.png) | [0.730 requests/s](evidence/query-1.json) |
| [P95 latency](evidence/query-2.png) | [1.762 seconds](evidence/query-2.json) during the controlled delay |
| [5xx rate](evidence/query-3.png) | [0 errors/s](evidence/query-3.json) with the zero fallback |
| [Grafana dashboard](evidence/dashboard.png) | Four panels and [live dashboard export](evidence/dashboard.json) |
| [Rule and condition](evidence/alert-detail.png) | [Firing](evidence/alert.png) with [healthy evaluation](evidence/rules.json) |

## Build and deploy

Use Bash with Docker, Kind, kubectl, OpenSSL and a default StorageClass. On Windows use Git Bash with Docker Desktop in Linux container mode. Run from the repository root.

```bash
git clone https://github.com/preeti2428/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
kind create cluster --name food-ese
for app in backend frontend; do
  docker build -t food-$app:v1 "$app"
  kind load docker-image food-$app:v1 --name food-ese
done
bash scripts/deploy.sh
kubectl -n food-ordering get pods,svc,pvc
```

The script uses your current context. It creates a random Secret once, waits for MySQL, then deploys both applications and monitoring. Use the script to render the Secret template. Keep the Secret with the database volume. The frontend NodePort is 30080. An optional [Ingress](k8s/07-ingress.yaml) requires an ingress controller and food.local DNS.

### Registry

[Frontend](https://github.com/users/preeti2428/packages/container/package/ssed-b-food-frontend) and [backend](https://github.com/users/preeti2428/packages/container/package/ssed-b-food-backend) use the v1 tag and a commit SHA tag in CI. To publish independently, authenticate with Docker to your own GHCR namespace first.

```bash
docker login ghcr.io
for app in backend frontend; do
  docker tag food-$app:v1 ghcr.io/preeti2428/ssed-b-food-$app:v1
  docker push ghcr.io/preeti2428/ssed-b-food-$app:v1
done
```

For a fresh cluster with registry access, replace the local build and load loop with `IMAGE_PREFIX=ghcr.io/preeti2428/ssed-b- TAG=v1 bash scripts/deploy.sh`. The CI job loads the exact built images into Kind before testing them. Its cluster is temporary.

## Access and verification

Run each forward in its own terminal. These URLs are local and remain available while the forwards run.

```bash
kubectl -n food-ordering port-forward svc/frontend 8081:80
kubectl -n food-ordering port-forward svc/backend 8080:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
```

1. Check all five deployments are ready and mysql-data is Bound.
2. Open [Campus Eats](http://localhost:8081), select a menu item and verify the FOOD- confirmation. The order ID should also appear in demo_orders.
3. Check [health](http://localhost:8080/health), [metrics](http://localhost:8080/actuator/prometheus) and the [Prometheus target](http://localhost:9090/targets). Allow two scrapes before running rate queries.
4. Sign in to [Grafana](http://localhost:3000/d/food/food-ordering-application-performance) as admin. Read the generated password privately with the final command below.

```bash
curl -fsS http://localhost:8081/api/menu
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://localhost:8081/api/orders
kubectl -n food-ordering exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h127.0.0.1 -ufood food -e "SELECT id,created_at FROM demo_orders ORDER BY created_at DESC LIMIT 5"'
kubectl -n food-ordering get secret food-secret -o jsonpath='{.data.GRAFANA_PASSWORD}' | base64 -d
```

## Monitoring

Use [Prometheus](http://localhost:9090/graph) to run these expressions. The [dashboard](grafana/food.json) plots each series over time.

**Traffic** counts completed HTTP requests per second averaged over five minutes, including health and monitoring requests.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**P95 latency** estimates the seconds within which 95% of requests completed. Summing by upper bound preserves the histogram buckets across routes.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

**Server errors** counts 5xx responses per second. The dashboard uses zero when no error series exists. Check target health separately because missing data can also indicate a scrape failure.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

**Availability** uses `up{job="food-ordering-spring"}` for scrape success. This cluster does not install kube-state-metrics. Verify actual pod readiness with kubectl.

### Demonstrate the latency alert

[Food API p95 over one second](grafana/alert.yaml) evaluates every 30 seconds. It requires p95 above 1 second for two continuous minutes and at least 0.2 requests per second over five minutes. Missing or low traffic returns zero. The controlled test enables a Spring profile with a 1.5 second delay on /test/slow, sends requests for 210 seconds and checks the Grafana firing state. The script removes the profile on exit. Allow five minutes for old requests to age out.

Use an isolated test cluster with ports 8080, 8081, 9090 and 3000 free. Stop the manual forwards first.

```bash
python -m pip install requests playwright
python -m playwright install chromium
bash scripts/check.sh
```

The [workflow](.github/workflows/verify.yml) collects the browser screenshots, query results, dashboard export, rule state and cluster output in the deployment-evidence artifact. Monitoring history is ephemeral. MySQL data survives a pod replacement while its PVC exists.
