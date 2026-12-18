# Campus Eats | Online Food Ordering System

**Prashant Jain** · 202401100400139 · CSE AIML · Section B

**Software Engineering and DevOps** · AI316B · End Semester Examination · Set B · Evening

[Student fork](https://github.com/Prashantjain451/SSED-ESE-Set-B) · [Starter project](https://github.com/atindeRR/SSED-ESE-Set-B) · [Image builds](https://github.com/Prashantjain451/SSED-ESE-Set-B/actions/workflows/images.yml)

This project adapts the [shared Set B implementation](https://github.com/arpit-1028/SSED-ESE-Set-B/tree/0a61e78f4cc933002376b44bd0f4d2e4daa7c6bd) with help from OpenAI Codex. The new deployment checks database connectivity before Spring Boot starts and verifies the volume identity across MySQL replacement. The workflow collects its own results.

## Q1 | Deployment

Angular 18 runs in unprivileged Nginx. The browser uses relative `/api/` paths forwarded to `backend:8080`. Spring Boot 3.3.5 uses JDBC to reach `mysql.food-ordering.svc.cluster.local:3306`. The server looks up prices and records each order and its items in one transaction. Invalid menu IDs roll back the order. The MySQL Deployment uses Recreate and a 1 GiB ReadWriteOnce PVC.

| Component | Registry image | Multi-stage build |
| --- | --- | --- |
| [Frontend](https://github.com/Prashantjain451/SSED-ESE-Set-B/pkgs/container/ai316b-139-food-frontend) | `ghcr.io/prashantjain451/ai316b-139-food-frontend:ese-b` | Node 22 and npm ci to Nginx 1.28 |
| [Backend](https://github.com/Prashantjain451/SSED-ESE-Set-B/pkgs/container/ai316b-139-food-backend) | `ghcr.io/prashantjain451/ai316b-139-food-backend:ese-b` | Maven and JDK 17 to Temurin JRE 17 |

[Publish workflow](.github/workflows/images.yml) tags both images with `ese-b` and the commit SHA, pushes both tags and pulls by digest. The verification workflow records the pulled digests in `evidence/images.txt`. The workflow uses a temporary job token. Only a publisher with package write access should push. Local build commands follow.

```bash
docker build -t ghcr.io/prashantjain451/ai316b-139-food-frontend:ese-b frontend
docker build -t ghcr.io/prashantjain451/ai316b-139-food-backend:ese-b backend
```

### Reproduce on Kubernetes

Use Bash, Docker, Kind, kubectl with Kustomize and OpenSSL. These commands use a fresh test cluster with dynamic storage.

```bash
git clone https://github.com/Prashantjain451/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
kind create cluster --name food --wait 120s
for component in frontend backend; do
  image="ghcr.io/prashantjain451/ai316b-139-food-$component:ese-b"
  docker pull "$image" || docker build -t "$image" "$component"
  kind load docker-image --name food "$image"
done
bash scripts/secrets.sh
kubectl apply -k k8s
kubectl apply -k .
for app in mysql backend frontend prometheus kube-state-metrics grafana; do
  kubectl -n food-ordering rollout status deployment/$app --timeout=210s
done
kubectl get pods,svc,pvc -n food-ordering
kubectl -n food-ordering get configmap,secret
```

The database name, server port and host come from the ConfigMap. Kustomize reads random credentials from ignored files. Keep both env files private and preserve MySQL credentials while reusing the volume. An init container waits for a successful SELECT 1 through the database Service. The backend only receives the application account. Its probes use `/health`. Test the database separately with `/api/menu`. Only the frontend uses a NodePort (30080).

Run each forward in its own terminal. URLs are local to the machine running kubectl. A completed CI run leaves no public service.

```bash
kubectl -n food-ordering port-forward svc/frontend 8082:80
kubectl -n food-ordering port-forward svc/backend 8080:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 13000:3000
```

Open [Campus Eats](http://localhost:8082), choose **Place demo order** and check the confirmation ID. To exercise the same routes from a terminal, run the following.

```bash
curl -fsS http://localhost:8080/health
curl -fsS http://localhost:8082/api/menu
curl -i -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}' http://localhost:8082/api/orders
curl -fsS http://localhost:8080/actuator/prometheus | grep '^http_server_requests_seconds_bucket' | head
```

For local Compose testing, generate secrets and run `docker compose --env-file k8s/mysql.env up --build` instead of starting Kubernetes. Both methods use port 8082.

## Q2 | Monitoring

The [scrape configuration](prometheus/prometheus.yml) collects Actuator and kube-state-metrics every five seconds. Check both jobs under [Prometheus targets](http://localhost:9090/targets). A namespace Role limits the exporter to reading Pods.

Open [Grafana](http://localhost:13000) as `admin` with the generated password in `monitoring/grafana.env`. Prometheus connects through its Kubernetes Service. Find **Food Ordering Application Performance** under Dashboards. See the [provisioning JSON](grafana/dashboard.json) and the export saved by the running Grafana instance in `evidence/dashboard-export.json`.

### PromQL

**HTTP request rate**

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Requests per second averaged over five minutes, including probes and metrics calls. Apply rate before summing to handle counter resets per series.

**95th percentile latency**

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

The histogram preserves each upper bound (le). This estimates the time in seconds below which 95% of requests finished.

**HTTP 5xx rate**

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Server error responses per second. Before the first 5xx series exists this query can return an empty result. The test deliberately produces HTTP 503 responses.

**Backend readiness**

```promql
sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})
```

Number of Ready backend Pods. This comes from kube-state-metrics independently of scrape health.

### Alert and controlled test

[Grafana](grafana/alert.yaml) checks the five-minute p95 every 10 seconds. It must exceed one second for two minutes. A minimum of 0.5 requests per second prevents sparse traffic from triggering the alert. The expression falls back to zero below that rate or with no samples. Query execution failures use the Error state.

The [verification workflow](.github/workflows/verify.yml) exercises the browser, checks a 201 response and a 400 rejection, replaces the MySQL Pod and retrieves the saved order. The temporary Spring `monitor-test` profile adds a 1.5-second endpoint and a controlled 503 endpoint. Both are accessible only on the backend. The test also calls the real menu. Grafana's API supplies rule states and the dashboard export. The script disables the profile after evidence collection. No notification delivery is configured.

Dispatch **Verify food ordering on Kubernetes** from the fork to repeat. Alternatively use a fresh Kind cluster with both images loaded, Python 3, Google Chrome, `pip install playwright==1.52.0 requests` and free ports 8080, 8082, 9090, 13000 and 18080. Run `bash scripts/verify.sh` from the root without manual forwards. The script restarts MySQL on this disposable cluster. If interrupted, restore normal operation with `kubectl -n food-ordering set env deployment/backend SPRING_PROFILES_ACTIVE-`. Deleting the Kind cluster deletes the local volume.

## Verification results

[Image build](https://github.com/Prashantjain451/SSED-ESE-Set-B/actions/runs/50278659928) · [Kubernetes run](https://github.com/Prashantjain451/SSED-ESE-Set-B/actions/runs/50278884267) · [Screenshots and logs](evidence) · [Dashboard export](evidence/dashboard-export.json)

The browser loaded the [menu](evidence/menu.png) and placed [order FOOD-911e69f7-afab-430f-89bc-e3017e6a7dba](evidence/order.png). The server returned HTTP 201 and rejected an invalid item with HTTP 400. After replacement of the MySQL Pod, the [same order and volume](evidence/persistence.txt) were still present.

[Both targets](evidence/targets.png) were UP. The [four panels](evidence/dashboard-full.png) used the Prometheus data source. The [recorded PromQL samples](evidence/queries.json) during the controlled latency and HTTP 503 test were as follows.

| Panel | Value |
| --- | --- |
| [Request rate](evidence/query-1.png) | 1.640 requests/s |
| [95th percentile latency](evidence/query-2.png) | 1.731 s |
| [HTTP 5xx rate](evidence/query-3.png) | 0.419 responses/s |
| Ready backend Pods | 1 |

The [rule history](evidence/states.txt) first recorded [Pending](evidence/alert-pending.png) at 10:48:24 UTC and [Firing](evidence/alert-firing.png) at 10:50:23 UTC. These are polling times. The configured hold period was two minutes. After the temporary test profile was removed, [all six Pods](evidence/final-pods.txt) were Ready.
