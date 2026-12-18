# Campus Eats | Set B

Angular and Nginx serve the menu on [localhost:30185](http://localhost:30185).
Nginx proxies /api to Spring Boot. Orders are stored in MySQL on a 1 GiB PVC.
See [the original question paper](ASSIGNMENT.md) for the submission requirements.

## Run on Docker Desktop

Use PowerShell in this directory with Linux containers, Kubernetes enabled and the docker-desktop context selected.
The local registry is loopback-only. The single node uses images built in the shared Docker image store.
For a remote cluster, push both tags to an accessible registry and replace localhost:5055 in both Deployment files.

```powershell
kubectl config current-context
# First run only. For an existing stopped registry use docker start food-lab-registry.
docker run -d --name food-lab-registry -p 127.0.0.1:5055:5000 registry:2
foreach ($app in 'backend','frontend') {
  docker build -t localhost:5055/food-${app}:1.0 $app
  docker push localhost:5055/food-${app}:1.0
}
.\database.ps1
kubectl rollout status deployment/mysql -n food-ordering
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
.\monitor.ps1
kubectl get pods,svc,pvc -n food-ordering
```

[Backend tags](http://localhost:5055/v2/food-backend/tags/list) and [frontend tags](http://localhost:5055/v2/food-frontend/tags/list) should both include 1.0.
The scripts generate random credentials on first use. Keep the Secrets with the database volume.
Do not apply the Secret template directly. The optional Ingress requires an ingress controller and food.local DNS.
For Compose alone, copy .env.example to .env, replace the passwords and run `docker compose up --build` on port 8081.

## Verification

Open the app and click Place demo order. Compare the [confirmation](evidence/order.png) with [database rows](evidence/orders.txt).
Check [pods, services and storage](evidence/cluster.txt) and [HTTP metrics](evidence/metrics.txt).

```powershell
Invoke-RestMethod http://localhost:30185/api/menu
Invoke-RestMethod http://localhost:30185/api/orders -Method Post -ContentType application/json -Body '{"items":[{"id":1}]}'
curl.exe http://localhost:30185/actuator/prometheus
# Keep each forwarding command running in its own terminal
kubectl -n food-ordering port-forward svc/prometheus 19090:9090
kubectl -n food-ordering port-forward svc/grafana 13001:3000
```

Open [Prometheus targets](http://localhost:19090/targets), [Grafana dashboard](http://localhost:13001/d/foodperf/food-ordering-application-performance) and [alert](http://localhost:13001/alerting/grafana/foodslow/view).
Grafana allows anonymous viewing for this local lab. Monitoring history is ephemeral. Kustomize provisions the dashboard, data source, rule and scrape config on deployment.

## PromQL and results

[Query 1](evidence/query1.png) measures requests per second across all routes, including probes.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

[Query 2](evidence/query2.png) measures the estimated 95th percentile in seconds from cumulative histogram buckets.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

[Query 3](evidence/query3.png) measures server errors per second, falling back to zero when no 5xx series exists.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
```

The [dashboard](evidence/dashboard.png) also shows backend scrape availability using `up{job="food-ordering-spring"}`. A value of 1 means [Prometheus scraped successfully](evidence/targets.png). Check this alongside the error rate.

## Controlled latency test

On an isolated demo deployment only, submit one order and wait for two 15-second scrapes.
Run `node slow-test.cjs` with Node 22 or newer. It holds a six-second read lock on demo_orders and sends 16 concurrent writes. The lock releases automatically.
The [test output](evidence/slow-test.txt) records successful delayed responses. Grafana checks every ten seconds.
The rule requires at least 0.1 requests/s over five minutes and p95 above one second for two continuous minutes.
It transitions from [pending](evidence/alert-initial.json) to [firing](evidence/alert.png). Allow five minutes for the slow samples to age out.
To refresh screenshots with Chrome installed, run `npm install --no-save --package-lock=false playwright-core` and `node capture.cjs` with both forwards active. This places another order.

