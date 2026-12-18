# SSED ESE Set B · Campus Eats

Campus Eats uses Angular and Nginx, Spring Boot, and MySQL. It runs in the `food-ordering` Kubernetes namespace. Prometheus scrapes Spring Boot Actuator and kube-state-metrics. Grafana provisions the dashboard and latency alert at startup. The [original question paper](EXAM.md) lists the Q1 and Q2 marking criteria.

## Q1 · Build and publish the application

The Dockerfiles use Node and Maven build stages and Nginx and JRE runtime stages. Angular uses the checked-in npm lockfile. Spring Boot reads the database host, port, name, and credentials from environment variables. The menu comes from the starter application. POST `/api/orders` stores each order in MySQL and returns its ID only after the insert succeeds.

| Image | Registry tags |
| --- | --- |
| `ghcr.io/gauravkkaushal/ssed-set-b-frontend:v1.0.0` | [Public frontend package](https://github.com/users/Gauravkkaushal/packages/container/package/ssed-set-b-frontend) |
| `ghcr.io/gauravkkaushal/ssed-set-b-backend:v1.0.0` | [Public backend package](https://github.com/users/Gauravkkaushal/packages/container/package/ssed-set-b-backend) |

To rebuild and push to this namespace, authenticate with `docker login ghcr.io` and run the following commands from the repository root. To publish to a different namespace, change the tags in the commands and the two Deployment manifests.

```powershell
docker build -t ghcr.io/gauravkkaushal/ssed-set-b-frontend:v1.0.0 ./frontend
docker build -t ghcr.io/gauravkkaushal/ssed-set-b-backend:v1.0.0 ./backend
docker push ghcr.io/gauravkkaushal/ssed-set-b-frontend:v1.0.0
docker push ghcr.io/gauravkkaushal/ssed-set-b-backend:v1.0.0
```

## Deploy in Kubernetes

Install Docker, `kubectl`, Kind, and PowerShell 7. Run these commands from the repository root. If you already have a cluster with dynamic storage provisioning, pass its kubeconfig to `deploy.ps1` and use a frontend port-forward.

```powershell
New-Item -ItemType Directory -Path .tools -Force | Out-Null
kind create cluster --name ssed-set-b --config k8s/kind.yaml --kubeconfig .tools/kubeconfig
pwsh -File scripts/deploy.ps1
```

The script creates random MySQL and Grafana passwords in Kubernetes Secrets and waits for the six Deployments. The MySQL [Secret template](k8s/02-secret.yaml) shows the required keys. MySQL initializes the database once on a 1 GiB PVC using the cluster's default StorageClass. The backend connects through `mysql.food-ordering.svc.cluster.local`. Its liveness probe checks `/health` and its readiness probe checks `/health?readiness=true`, including the database. The frontend uses NodePort `30080`, which Kind maps to loopback port `8080`.

| Service | Local URL |
| --- | --- |
| Angular storefront | [http://127.0.0.1:8080](http://127.0.0.1:8080) |
| Prometheus targets | [http://127.0.0.1:9090/targets](http://127.0.0.1:9090/targets) |
| Grafana dashboard | [Food Ordering Application Performance](http://127.0.0.1:3000/d/food-ordering-performance) |
| Grafana latency rule | [Food Ordering API p95 latency above 1 second](http://127.0.0.1:3000/alerting/grafana/food-ordering-p95/view) |
| Spring Boot metrics | [http://127.0.0.1:8082/actuator/prometheus](http://127.0.0.1:8082/actuator/prometheus) |

Open separate terminals for the services you want to inspect. The frontend forward is for clusters without the supplied Kind port mapping.

```powershell
kubectl --kubeconfig .tools/kubeconfig -n food-ordering port-forward svc/frontend 8080:80
kubectl --kubeconfig .tools/kubeconfig -n food-ordering port-forward svc/prometheus 9090:9090
kubectl --kubeconfig .tools/kubeconfig -n food-ordering port-forward svc/grafana 3000:3000
kubectl --kubeconfig .tools/kubeconfig -n food-ordering port-forward svc/backend 8082:8080
```

Log into Grafana as `admin`. Read the password from the cluster in a private terminal.

```powershell
$password = kubectl --kubeconfig .tools/kubeconfig -n food-ordering get secret grafana-admin -o 'jsonpath={.data.password}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($password))
```

### Verify the deployment and order persistence

```powershell
$k = @('--kubeconfig', '.tools/kubeconfig', '-n', 'food-ordering')
kubectl @k get pods -o wide
kubectl @k get svc
kubectl @k get pvc
$menu = Invoke-RestMethod http://127.0.0.1:8080/api/menu
$menu | Format-Table
$body = @{ items = @($menu[0]) } | ConvertTo-Json -Depth 4
$order = Invoke-RestMethod http://127.0.0.1:8080/api/orders -Method Post -ContentType application/json -Body $body
$order | ConvertTo-Json -Depth 4
kubectl @k rollout restart deployment/mysql
kubectl @k rollout status deployment/mysql --timeout=180s
$mysqlPod = (kubectl @k get pods -l app=mysql -o json | ConvertFrom-Json).items |
  Where-Object { -not $_.metadata.deletionTimestamp -and ($_.status.conditions | Where-Object { $_.type -eq 'Ready' -and $_.status -eq 'True' }) } |
  Select-Object -First 1 -ExpandProperty metadata | Select-Object -ExpandProperty name
"SELECT order_id FROM demo_orders WHERE order_id = '$($order.orderId)';" |
  kubectl @k exec -i $mysqlPod -- sh -ec 'MYSQL_PWD=$MYSQL_PASSWORD exec mysql -h127.0.0.1 -u$MYSQL_USER $MYSQL_DATABASE'
```

The application Pods should report `1/1` Ready. The backend and MySQL Services use ClusterIP, the frontend uses NodePort, and the MySQL claim should be `Bound`. In the browser, open the storefront and click **Place demo order** to confirm the Angular flow. The database query should return the same order ID after the MySQL Pod is replaced.

## Q2 · Monitoring

Prometheus scrapes `/actuator/prometheus` from the backend Service DNS name every 10 seconds. The [Prometheus configuration](monitoring/prometheus.yml) also scrapes kube-state-metrics. Check both targets on the Targets page. The metrics endpoint should expose `http_server_requests_seconds_count` and `http_server_requests_seconds_bucket` after requests reach Spring Boot.

Run these in the Prometheus Query page or through its `/api/v1/query` endpoint. Use Table for the current value and Graph for a time range.

| Query | PromQL | Interpretation |
| --- | --- | --- |
| HTTP request rate | `sum(rate(http_server_requests_seconds_count[5m]))` | Estimated total requests per second across backend routes over five minutes. |
| p95 response latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | Estimated duration in seconds below which 95% of responses completed. `le` preserves bucket boundaries when aggregating routes. |
| HTTP 5xx rate | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Estimated 5xx responses per second. A new backend may return an empty vector until its first 5xx response. |

The [Grafana dashboard JSON](monitoring/grafana/food-ordering-dashboard.json) contains four time-series panels and uses the provisioned Prometheus data source. Its HTTP panels scope their queries to the Spring Boot scrape job. The 5xx panel displays zero when the scrape is healthy and a 5xx series is absent. The fourth panel counts Ready backend Pods from kube-state-metrics.

### Demonstrate the latency alert

The [rule](monitoring/grafana/alert-rules.yaml) evaluates every 20 seconds. It fires after the p95 latency of `/api/menu` and `/api/orders` is above one second continuously for two minutes. The five-minute customer request rate must reach 0.1 requests per second, or about six requests per minute. Health checks and scrapes are excluded from the alert, and a no-data evaluation stays in the Normal state.

With the Grafana and Prometheus port-forwards open, run the following against the dedicated Kind lab. The drill installs a temporary MySQL trigger, submits intermittent orders that return HTTP 500, and sends delayed successful orders for four minutes. This produces observations from the application's Micrometer histogram. The script removes the trigger in its `finally` block.

```powershell
pwsh -File scripts/demo-alert.ps1
```

Open the rule details while the drill runs and observe `Normal` → `Pending` → `Firing`. The five-minute lookback can retain delayed requests for several minutes after the drill. If the process is forcibly terminated, remove the trigger from the dedicated lab before resuming normal testing.

```powershell
'DROP TRIGGER IF EXISTS ssed_latency_drill;' |
  kubectl --kubeconfig .tools/kubeconfig -n food-ordering exec -i deployment/mysql -- sh -ec 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql -uroot $MYSQL_DATABASE'
```

## Evidence and submission

The [evidence index](evidence/README.md) links to the recorded outputs, dashboard export, and screenshots. The instructor can reproduce the localhost URLs from the commands above. On the working local machine, Kind maps the storefront to [port 18080](http://127.0.0.1:18080) because port 8080 was already occupied.

- [Completed project in the GitHub fork](https://github.com/Gauravkkaushal/SSED-ESE-Set-B/tree/set-b-implementation)
- [Submission pull request #60](https://github.com/atindeRR/SSED-ESE-Set-B/pull/60)
- [Kubernetes manifests](k8s/) and [monitoring configuration](monitoring/)
- [Original exam instructions](EXAM.md)
