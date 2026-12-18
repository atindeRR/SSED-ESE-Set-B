# Campus Eats · Online Food Ordering System

**Set B · AI316B** | Ayush Kumar · 202401100400064 · AIML-A

[Question paper](docs/SET-B.md) · [Fork](https://github.com/Ayush824216/SSED-ESE-Set-B) · [Image build](https://github.com/Ayush824216/SSED-ESE-Set-B/actions/runs/50253819470)

Angular runs behind Nginx. Its /api requests reach Spring Boot via backend:8080. Spring uses mysql:3306 through Kubernetes DNS and parameterized JDBC writes to demo_orders. The MySQL deployment uses a Recreate strategy and a 1 GiB ReadWriteOnce claim. The Secret template receives generated credentials at installation. Keep the Secret if reusing the volume.

## Images and deployment

| Component | Registry | Pull reference |
| --- | --- | --- |
| Angular | [Frontend](https://github.com/users/Ayush824216/packages/container/package/ese-b-frontend) | ghcr.io/ayush824216/ese-b-frontend:v1 |
| Spring Boot | [Backend](https://github.com/users/Ayush824216/packages/container/package/ese-b-backend) | ghcr.io/ayush824216/ese-b-backend:v1 |

Use Docker, Kind, kubectl, Bash, OpenSSL and Python 3. The verification script also uses curl and jq. Run from a writable directory. Select an isolated cluster with a default StorageClass. Run the deployment script from the repository root. It expands the Secret template before applying it.

```bash
git clone https://github.com/Ayush824216/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
kind create cluster --name eats
for part in frontend backend; do
  image=ghcr.io/ayush824216/ese-b-$part:v1
  docker pull "$image"
  kind load docker-image "$image" --name eats
done
bash scripts/deploy.sh
kubectl -n food-ordering get pods,svc,pvc
```

To rebuild locally use `docker build -t ghcr.io/ayush824216/ese-b-frontend:v1 frontend` and the equivalent backend command. The publishing workflow builds both images and pushes v1 and commit tags with the fork's GitHub Actions token.

## Access

On Windows after deployment, run `./scripts/open.ps1` from PowerShell to discover free ports. Otherwise start each command in a separate terminal. These URLs work while the respective forwards are running. The CI cluster is temporary.

| Service | URL | Command |
| --- | --- | --- |
| Application | http://127.0.0.1:18081 | `kubectl -n food-ordering port-forward svc/frontend 18081:80` |
| Health | http://127.0.0.1:18082/health | `kubectl -n food-ordering port-forward svc/backend 18082:8080` |
| Metrics | http://127.0.0.1:18082/actuator/prometheus | Same backend forward |
| Prometheus | http://127.0.0.1:19090/targets | `kubectl -n food-ordering port-forward svc/prometheus 19090:9090` |
| Grafana | http://127.0.0.1:13000/d/food-perf | `kubectl -n food-ordering port-forward svc/grafana 13000:3000` |

NodePort 30081 also works on a reachable node IP. If an Ingress controller is available, apply k8s/07-ingress.yaml and resolve food.local to that controller. For Grafana, sign in as admin. Retrieve the generated password privately with `kubectl -n food-ordering get secret grafana-auth -o jsonpath='{.data.password}' | base64 -d` in Bash. Do not commit it.

## Demo order

Click **Place demo order** or use the following calls. The frontend proxy should return the menu and an order ID. Check that mysql-data is Bound and match the ID in the database.

```bash
curl -fsS http://127.0.0.1:18081/api/menu
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}' http://127.0.0.1:18081/api/orders
kubectl -n food-ordering exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h 127.0.0.1 -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT order_id, created_at FROM demo_orders LIMIT 10"'
```

## Monitoring

Prometheus scrapes backend.food-ordering.svc.cluster.local:8080/actuator/prometheus every five seconds. The food-api target must be UP. Grafana provisions the Prometheus data source, dashboard and alert from the grafana directory.

| PromQL | Interpretation |
| --- | --- |
| `sum(rate(http_server_requests_seconds_count[5m]))` | Average requests per second over five minutes, including probes. |
| `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | Estimated 95th percentile in seconds across the combined histogram buckets. |
| `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Server errors per second. A series may be absent until the first error. |
| `up{job="food-api"}` | Scrape reachability, 1 for success and 0 for failure. This installation does not include kube-state-metrics. For individual pod readiness use kubectl get pods. |

The alert evaluates every 10 seconds and requires p95 strictly above 1 second for 2 minutes. The expression returns zero below 0.1 requests/second to avoid idle alerts. For a disposable test cluster only, run the following instead of the normal deployment. The slow and error endpoints are disabled by default and are never routed through Nginx.

```bash
DEMO=true bash scripts/deploy.sh
python3 -m pip install requests playwright
python3 -m playwright install chromium
bash scripts/verify.sh
kubectl -n food-ordering set env deployment/backend DEMO_ENABLED-
```

Three workers request a 1.6 second response, a controlled 500 and the menu in a loop. The test waits for the Grafana evaluation, captures the dashboard and saves PromQL API output. After stopping traffic allow five minutes for the sample window to clear. Removing a disposable cluster with `kind delete cluster --name eats` also removes its database.

## Verification record

[Kind run 50254745049](https://github.com/Ayush824216/SSED-ESE-Set-B/actions/runs/50254745049) · [All screenshots and raw results](docs/evidence/) · [Grafana export](docs/evidence/dashboard.json)

| Check | Captured evidence |
| --- | --- |
| Kubernetes | [Pods, services and bound storage](docs/evidence/cluster.txt) |
| Ordering | [Menu](docs/evidence/menu.png) · [Browser confirmation](docs/evidence/order.png) · [API response](docs/evidence/order.json) · [Matching MySQL row](docs/evidence/mysql.txt) |
| Metrics | [Actuator output](docs/evidence/metrics.txt) · [Target status](docs/evidence/targets.png) |
| PromQL | [Request rate](docs/evidence/query-1.png) · [p95](docs/evidence/query-2.png) · [5xx rate](docs/evidence/query-3.png) · [Availability](docs/evidence/query-4.png) |
| Grafana | [Dashboard](docs/evidence/grafana.png) · [Rule](docs/evidence/alert-config.png) · [Evaluation](docs/evidence/evaluation.png) · [Alerts](docs/evidence/alerts.png) |

The browser and API tests place separate orders. The MySQL check matches the API order ID. The elevated error rate and latency are intentional test traffic. Query screenshots show the Prometheus API responses with their expressions. The cluster and its loopback addresses exist only during the test.

ChatGPT and Codex assisted with implementation, deployment, verification and documentation.
