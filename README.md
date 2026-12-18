# Campus Eats | SSED Set B

**Udit Kastwar** · 2400291530199 · CSE (AI & ML) · Section C · AI316B

[Question paper and marking scheme](QUESTION.md) · [Practical branch](https://github.com/kastwaru/SSED-ESE-Set-B/tree/practical/2400291530199)

## Q1 — Deploy the food ordering application

Use Docker Desktop with Linux containers, Ubuntu WSL2, Kind, kubectl and PowerShell. Run from the repository root. The Windows Docker and kubectl clients are available inside Ubuntu as docker.exe and kubectl.exe through WSL interoperability. All manifests target the food-ordering namespace. The live Kind node reused the locally imported Docker Hub images with IfNotPresent to avoid repeated slow network transfers. Empty nodes pull the public registry tags. Use a dedicated cluster with a default StorageClass.

```powershell
git clone -b practical/2400291530199 https://github.com/kastwaru/SSED-ESE-Set-B.git
Set-Location SSED-ESE-Set-B
docker desktop start
kind create cluster --name eats --image kindest/node:v1.32.2 --wait 180s
kubectl config use-context kind-eats
wsl -d Ubuntu -- kubectl.exe get nodes
```

### Images

[Angular / Nginx](https://hub.docker.com/r/kastwaru/eats-frontend) and [Spring Boot / Java 17](https://hub.docker.com/r/kastwaru/eats-backend) use separate build and runtime stages. Only the compiled browser output or executable JAR enters the runtime image. To rebuild as the registry owner, sign in interactively and run the following. Other users can deploy the published tags directly or replace the repository names in both commands and manifests.

```powershell
docker login
docker build -t kastwaru/eats-backend:setb backend
docker build -t kastwaru/eats-frontend:setb frontend
docker push kastwaru/eats-backend:setb
docker push kastwaru/eats-frontend:setb
```

### Deploy and inspect

```powershell
./deploy.ps1
./monitor.ps1
kubectl -n food-ordering wait --for=condition=Available deployment --all --timeout=15m
kubectl -n food-ordering get pods
kubectl -n food-ordering get svc
kubectl -n food-ordering get pvc
```

Use deploy.ps1 to render the Secret template in memory. Applying the raw template directly would store placeholders. Keep the generated Secret with the PVC across restarts. The ConfigMap specifies the database, host, profile and server port. Spring uses the application account only. MySQL mounts mysql-data at /var/lib/mysql. Its single replica uses Recreate to avoid overlapping writers. Spring initializes the orders table and inserts each order before returning its UUID.

The frontend NodePort is 30080. On Docker Desktop the Kind node is internal, so run each command in a separate terminal and leave it open. Restart a forward if its selected pod changes.

```powershell
kubectl -n food-ordering port-forward svc/frontend 8080:80
kubectl -n food-ordering port-forward svc/backend 8081:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3001:3000
```

Open [Campus Eats](http://127.0.0.1:8080), check the three menu cards and click **Place demo order**. Nginx forwards /api/ to backend:8080. Spring resolves mysql through Service DNS. Both application containers have CPU and memory requests and limits. The backend startup, liveness and readiness probes call /health. The order test checks database connectivity separately.

```powershell
curl.exe -s http://localhost:8081/health
curl.exe -s http://localhost:8080/api/menu
curl.exe -i http://localhost:8080/api/orders -H "Content-Type: application/json" -d @order.json
kubectl -n food-ordering exec -it deploy/mysql -- sh
# In the container, compare the IDs with the browser and API responses
MYSQL_PWD=$MYSQL_PASSWORD mysql -u$MYSQL_USER food -e 'SELECT id,created_at FROM orders'
exit
kubectl -n food-ordering rollout restart deploy/mysql
kubectl -n food-ordering rollout status deploy/mysql
# Repeat the SQL check with the replacement pod
```

## Q2 — Observe the same backend

Spring Actuator and Micrometer publish [HTTP counters and histogram buckets](http://127.0.0.1:8081/actuator/prometheus). The Prometheus configuration in prometheus/prometheus.yml scrapes backend:8080 every 15 seconds. Check [Targets](http://127.0.0.1:9090/targets) for UP. Generate requests across multiple scrapes before querying [Prometheus](http://127.0.0.1:9090/graph).

### 1. HTTP throughput

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

The sum gives requests per second averaged over five minutes across all routes and statuses, including probes.

### 2. HTTP latency

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

The sum preserves each cumulative upper bound (le). Prometheus interpolates the time in seconds within which about 95% of responses completed.

### 3. Server errors

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

This counts 500–599 responses per second. A missing series before the first failure differs from a measured zero. The load script generates repeated controlled HTTP 500 responses.

### Grafana and alert test

Open [Grafana](http://127.0.0.1:3001) as admin using the password from the grafana-admin Secret. To copy it locally without printing it, use the following command and clear the clipboard after login.

```powershell
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String((kubectl -n food-ordering get secret grafana-admin -o jsonpath='{.data.password}'))) | Set-Clipboard
```

[Food Ordering Application Performance](http://127.0.0.1:3001/d/food/food-ordering-application-performance) uses the provisioned Prometheus source at http://prometheus:9090. The first three time series use the queries above. The fourth plots up{job="food-ordering-spring"} (1 for a successful scrape, 0 for failure). This cluster has no kube-state-metrics. Use kubectl get pods for actual readiness.

Run the following from the project root while the backend forward is active.

```powershell
wsl -d Ubuntu -- python3 load.py
```

If Ubuntu uses isolated networking, run python load.py on Windows instead. For four minutes the script alternates menu calls with 1.6-second lab responses and requests a deliberate 500 every sixth iteration. The lab profile enables these routes only on the backend. Remove SPRING_PROFILES_ACTIVE from the ConfigMap and restart the backend after the exercise to disable them.

Watch [the rule](http://127.0.0.1:3001/alerting/grafana/food-latency/view). Grafana checks every 20 seconds. The five-minute p95 must exceed one second continuously for two minutes. A PromQL set intersection requires more than 0.1 API or lab requests per second, excluding health and scrape traffic from the traffic gate. No data maps to OK. Expect Pending then Firing, with recovery after the slow samples age out. No email is required.

The dashboard JSON and provisioning files are in grafana/. The live Grafana API export is grafana/dashboard-export.json. The monitoring ConfigMaps are built from files by monitor.ps1. After editing them, rerun the script and restart the two monitoring Deployments to reload mounts. Monitoring history is ephemeral. Only MySQL requires persistent storage.


## Verified results (18 December 2026)

The following measurements and screenshots were collected from the running Docker Desktop Kind cluster. All five pods were 1/1 Ready; MySQL used a Bound 1 GiB claim. Both images were built, pushed and checked by registry digest.

| Image | Docker Hub digest |
|---|---|
| kastwaru/eats-frontend:setb | sha256:ef4885c18a7c520b68b728763284c803fdb3c4ad73c7e1eb991e22758fc42f5e |
| kastwaru/eats-backend:setb | sha256:e134bb1a3d20f0f7a9be545158d64207e46902171135f006544148bf3e3d3626 |

The browser returned order FOOD-4427d4a6-5833-4ed6-afce-8261fa189a8d; a separate API call returned HTTP 200 with order FOOD-24ce506f-b55f-45f8-a29c-8f54bdf8e3b4. Both IDs remained in MySQL after replacement of its pod.

| Check | Observed result | Evidence |
|---|---|---|
| WSL2, Kind and storage | Node Ready, PVC Bound | [Cluster](evidence/cluster.png) |
| Registry | Both tags published | [Images](evidence/images.png) |
| Kubernetes | All five pods Ready | [Deployments](evidence/deploy.png) |
| Menu and order | Menu loaded; browser order succeeded | [Menu](evidence/menu.png), [order](evidence/order.png), [API](evidence/api.png) |
| Persistence | Both recorded IDs after restart | [Before](evidence/db1.png), [after](evidence/db2.png) |
| Metrics and target | Histogram and counters present; target UP | [Metrics](evidence/metrics.png), [target](evidence/targets.png) |
| Request rate | 0.598 requests/s | [Query 1](evidence/q1.png) |
| p95 response latency | 1.715 s | [Query 2](evidence/q2.png) |
| HTTP 5xx rate | 0.0266 errors/s | [Query 3](evidence/q3.png) |
| Grafana | Four populated panels | [Dashboard](evidence/dashboard.png) |
| Latency alert | Pending then Firing; p95 1.736 s at Firing capture | [Pending](evidence/alert-pending.png), [Firing](evidence/alert.png), [rules](evidence/rules.png) |

The observed values vary with request load and scrape timing. Grafana's scheduler requires an interval that is a multiple of 10 seconds, so the working rule uses 20 seconds. The Windows Python load test was used because WSL's localhost did not reach the Windows forward. All URLs are local port-forwards and require the running cluster.

**Practical PDF:** [Udit_Kastwar_Set_B.pdf](Udit_Kastwar_Set_B.pdf)

**Instructor pull request:** [Set B practical submission #51](https://github.com/atindeRR/SSED-ESE-Set-B/pull/51).
