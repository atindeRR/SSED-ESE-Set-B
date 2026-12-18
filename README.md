# Campus Eats | SSED ESE Set B (AI316B)

| Name | Registration number | Branch and section | GitHub | Docker Hub |
| --- | --- | --- | --- | --- |
| Harshit Kumar Kushwaha | 202401100400096 | CSE AIML-B | Harshitkushwahax | harshitx1 |

[Question paper](https://github.com/atindeRR/SSED-ESE-Set-B/blob/a29f144d3a40c11d98a1d8f100cfec6641b42029/README.md) · [Submission fork](https://github.com/Harshitkushwahax/SSED-ESE-Set-B_96) · [Submission Pull Request #9](https://github.com/atindeRR/SSED-ESE-Set-B/pull/9)

```text
Browser → NodePort → NGINX + Angular → /api/* → Spring Boot
                                                    ├── JDBC → MySQL → 1 GiB PVC
                                                    └── Actuator ← Prometheus ← Grafana
```

Campus Eats displays a sample menu and accepts demo orders. Angular 18 uses same-origin API requests and NGINX proxies them through the backend Service. Spring Boot uses Java 17, Actuator, Micrometer and JDBC. The starter menu and orders use in-memory demo data. The backend readiness check authenticates to MySQL 8.4, and the PVC preserves the database across pod replacement.

| Path | Contents |
| --- | --- |
| `frontend/`, `backend/` | Starter applications, multi-stage Dockerfiles and build inputs |
| `docker-compose.yml`, `.env.example` | Local application and MySQL stack |
| `k8s/`, `kustomization.yaml` | Application and monitoring Deployments, Services and configuration |
| `prometheus/`, `grafana/` | Scrape, dashboard, data source and alert provisioning |
| `screenshots/`, `submission/` | Verification evidence and report |

## Build and publish

Use Docker with Linux containers. Authenticate with `docker login -u harshitx1` if Docker requires it.

```powershell
docker build --progress plain -t harshitx1/food-ordering-frontend:latest frontend
docker build --progress plain -t harshitx1/food-ordering-backend:latest backend
docker image ls --filter "reference=harshitx1/food-ordering-*"
docker push harshitx1/food-ordering-frontend:latest
docker push harshitx1/food-ordering-backend:latest
docker buildx imagetools inspect harshitx1/food-ordering-frontend:latest
docker buildx imagetools inspect harshitx1/food-ordering-backend:latest
```

[Frontend image](https://hub.docker.com/r/harshitx1/food-ordering-frontend/tags) · [Backend image](https://hub.docker.com/r/harshitx1/food-ordering-backend/tags)

For Compose, copy `.env.example` to `.env`, replace both password placeholders, and run `docker compose up -d --build`. Open [Campus Eats on port 8080](http://127.0.0.1:8080/). Run `docker compose down` to stop the stack and retain the database volume.

## Deploy to Kubernetes

Use a cluster with a default StorageClass. For unpublished images on kind, run `kind load docker-image harshitx1/food-ordering-frontend:latest harshitx1/food-ordering-backend:latest --name <cluster-name>`. On Minikube use `minikube image load <image>` for each image. If rebuilding an existing tag, load the replacement before restarting its Deployment.

Generate credentials once in a fresh namespace. The Secret template `k8s/02-secret.yaml` documents the keys and is excluded from Kustomize. Use the same Secret with an initialized MySQL PVC, since changing Secret values alone cannot rotate database credentials.

```powershell
kubectl config current-context
kubectl get storageclass
kubectl apply -f k8s/00-namespace.yaml
function New-LabPassword { [Guid]::NewGuid().ToString('N') + [Guid]::NewGuid().ToString('N') }
@{
  apiVersion = 'v1'
  kind = 'Secret'
  metadata = @{name = 'food-credentials'; namespace = 'food-ordering'}
  type = 'Opaque'
  stringData = @{
    MYSQL_USER = 'food'
    MYSQL_PASSWORD = (New-LabPassword)
    MYSQL_ROOT_PASSWORD = (New-LabPassword)
    GF_SECURITY_ADMIN_PASSWORD = (New-LabPassword)
  }
} | ConvertTo-Json -Depth 5 -Compress | kubectl create -f -
kubectl apply --dry-run=server -k .
kubectl apply -k .
kubectl -n food-ordering wait --for=condition=Available deployment --all --timeout=8m
kubectl get nodes
kubectl get namespaces
kubectl -n food-ordering get pods,deployments,services,pvc -o wide
```

The ConfigMap supplies the port, database hostname and name. The backend reads `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`. Liveness uses `/health`. Readiness uses `/health?readiness=true` and runs `SELECT 1` with the application database account.

Start each port-forward in its own terminal. If running on a reachable node, use `kubectl -n food-ordering get svc frontend` to find the assigned NodePort and visit `http://<node-ip>:<node-port>`.

```powershell
kubectl -n food-ordering port-forward svc/frontend 18080:80
kubectl -n food-ordering port-forward svc/backend 18081:8080
kubectl -n food-ordering port-forward svc/prometheus 19090:9090
kubectl -n food-ordering port-forward svc/grafana 13000:3000
```

Open [Campus Eats](http://127.0.0.1:18080/) and click **Place demo order**, or run these endpoint checks.

```powershell
Invoke-RestMethod http://127.0.0.1:18080/api/menu
Invoke-RestMethod http://127.0.0.1:18080/api/orders -Method Post -ContentType 'application/json' -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod http://127.0.0.1:18081/health
Invoke-RestMethod 'http://127.0.0.1:18081/health?readiness=true'
(Invoke-WebRequest http://127.0.0.1:18081/actuator/prometheus).Content -split "\n" |
  Select-String '^http_server_requests_seconds_(count|bucket)'
```

## Monitoring

Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 15 seconds. Check that the backend is UP in [Prometheus Targets](http://127.0.0.1:19090/targets). Make a menu request, wait for two scrapes, then use [Prometheus Query](http://127.0.0.1:19090/query).

**HTTP request rate** measures instrumented requests per second.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**HTTP p95 response latency** estimates the duration below which 95% of responses completed, in seconds.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

**HTTP 5xx response rate** measures server errors per second. The raw query is empty until a matching series exists. The dashboard shows zero when instrumented traffic exists and the 5xx series is absent.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Sign in to [Grafana](http://127.0.0.1:13000/) as `admin`. Retrieve the generated password locally and keep it out of evidence captures.

```powershell
$encoded = kubectl -n food-ordering get secret food-credentials -o 'jsonpath={.data.GF_SECURITY_ADMIN_PASSWORD}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($encoded))
```

Open [Food Ordering Application Performance](http://127.0.0.1:13000/d/food-ordering-performance). It shows request rate, p95 latency, 5xx response rate and scrape availability. The lab uses Prometheus `up` for service-level scrape availability. Pod readiness can be checked with `kubectl -n food-ordering get pods -l app=backend`. Kube-state-metrics is optional and is not installed by this stack.

### Verify alerting

Open [Grafana Alert rules](http://127.0.0.1:13000/alerting/list). **Food Ordering API p95 exceeds 1 second** evaluates every 30 seconds and fires after two minutes above 1 second with a five-minute request rate of at least 0.2 requests per second for menu and order traffic. An idle healthy target evaluates to zero.

In the local lab, run this controlled load test. Watch the rule for Pending and Firing. Restart the frontend port-forward if it exits. The cleanup removes the temporary menu delay, and slow samples expire from the window within five minutes.

```powershell
try {
  kubectl -n food-ordering set env deployment/backend DEMO_MENU_DELAY_MS=1500
  kubectl -n food-ordering rollout status deployment/backend --timeout=3m
  $until = (Get-Date).AddMinutes(5)
  while ((Get-Date) -lt $until) {
    Invoke-RestMethod http://127.0.0.1:18080/api/menu -TimeoutSec 5 | Out-Null
  }
} finally {
  kubectl -n food-ordering set env deployment/backend DEMO_MENU_DELAY_MS-
  kubectl -n food-ordering rollout status deployment/backend --timeout=3m
}
```

## Evidence, troubleshooting and cleanup

See [verification evidence](screenshots/). For additional captures, use the commands above to show the image tags and digests, Pods, Services, PVC, and HTTP responses. Capture the frontend menu and order confirmation, Prometheus targets and query results, Grafana dashboard, and the alert rule in Pending or Firing. Save captures in `screenshots/`.

- **ImagePullBackOff** Verify the tag or load it into the cluster image store before restarting the Deployment.
- **Pending PVC** Check the default StorageClass and `kubectl -n food-ordering describe pvc mysql-data`.
- **Backend unready** Inspect `kubectl -n food-ordering logs deployment/backend` and MySQL logs. Confirm the Secret matches the credentials used to initialize the database.
- **Missing Grafana resources** Inspect `kubectl -n food-ordering logs deployment/grafana`. Provisioning files are mounted from generated ConfigMaps. Monitoring storage is ephemeral in this lab.
- **Cleanup** Stop the port-forwards with Ctrl+C. Use `kubectl delete namespace food-ordering` only when you intend to delete the lab and its PVC. In Compose, `docker compose down -v` also deletes data.

Submit the fork, the instructor Pull Request link and the repository evidence on Moodle.

Configuration references. [Kubernetes Kustomize](https://kubernetes.io/docs/tasks/manage-kubernetes-objects/kustomization/) · [Grafana alert provisioning](https://grafana.com/docs/grafana/latest/alerting/set-up/provision-alerting-resources/file-provisioning/)
