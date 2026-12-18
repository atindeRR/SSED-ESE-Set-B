# Campus Eats — SSED ESE Set B (AI316B)

Student: **Abhishek Kumar Singh** | AIML, 3rd year, 5th semester | University roll number: 202401100400009

Deploy and monitor the supplied Angular / Spring Boot / MySQL food ordering application on Kubernetes. [Original question paper](docs/question-paper.md).

## Architecture

Browser → NodePort / port forwarding → Angular + Nginx → backend ClusterIP (Spring REST API) → MySQL ClusterIP + persistent volume.
Prometheus scrapes the backend metrics over service DNS. Grafana reads Prometheus and evaluates the p95 latency alert.

## Automated deployment (recommended)

Open [GitHub Actions](https://github.com/ThakurAbhishek-webdev/SSED-ESE-Set-B/actions). Enable workflows on the fork if prompted. Choose **Build, deploy and verify Food Ordering → Run workflow → master**.

The workflow builds both multi-stage images, attempts to publish commit-tagged images to GitHub Container Registry (registry failures are recorded independently), starts a temporary Kind cluster, loads the exact same images, deploys MySQL and application/monitoring manifests, verifies API retrieval/order persistence/metrics, generates controlled slow traffic and captures real screenshots and API output. Download the **food-ordering-evidence** artifact from the completed run. A green run and actual output are required as evidence; configurations alone are not proof.

Images (tag = workflow commit SHA):
- `ghcr.io/thakurabhishek-webdev/ssed-ese-set-b-backend:<SHA>`
- `ghcr.io/thakurabhishek-webdev/ssed-ese-set-b-frontend:<SHA>`

See [GitHub packages](https://github.com/ThakurAbhishek-webdev?tab=packages) after a successful push. GHCR packages may be private by default; grant the examiner access or make the packages public if authorized. CI loads the built image tags into Kind to avoid anonymous registry pull restrictions.

## Windows one-click local setup

Start Docker Desktop and wait for the Linux engine to run. Extract the ZIP completely, then double-click `START-WINDOWS.cmd`. The launcher builds images, sets up Kind, applies manifests, waits for Pod readiness and verifies API health, the metrics histogram, and the Prometheus target. It prints the actual URLs and Grafana credentials and opens the frontend. Keep its PowerShell window open while using the app. Backend defaults to port 18080 because port 8080 may already be occupied. Other occupied ports will be skipped automatically. The first run needs internet and can take several minutes.

## Manual local setup (Linux/WSL with Docker, kubectl, Kind or Minikube)

```bash
git clone https://github.com/ThakurAbhishek-webdev/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
kind create cluster --name food-lab
kubectl config use-context kind-food-lab
docker login
export REGISTRY_PREFIX=docker.io/YOUR_DOCKERHUB_USERNAME
export TAG=v1
bash scripts/build-publish.sh
export BACKEND_IMAGE="$REGISTRY_PREFIX/food-backend:$TAG"
export FRONTEND_IMAGE="$REGISTRY_PREFIX/food-frontend:$TAG"
kind load docker-image --name food-lab "$BACKEND_IMAGE" "$FRONTEND_IMAGE"
bash scripts/deploy.sh
```

Use public Docker Hub repositories or appropriate image pull credentials on a remote cluster. For Minikube replace Kind setup/load with `minikube start`, `minikube image load "$BACKEND_IMAGE"` and `minikube image load "$FRONTEND_IMAGE"`. Default StorageClass must provision a ReadWriteOnce 1Gi PVC. If PVC remains Pending, inspect `kubectl describe pvc mysql-data -n food-ordering` and install a supported local provisioner before retrying.

The deployment script creates random credentials only when Secrets do not exist. The checked-in Secret manifest is a template; never apply it over an initialized database, and never commit real credentials. MySQL stores orders in the persistent database (not an in-memory list).

### URLs (while local port-forwards are running)

Run these commands in separate terminals from the same active Kubernetes context:

| URL | Command |
|---|---|
| Application http://localhost:8088 | `kubectl -n food-ordering port-forward svc/frontend 8088:80` |
| Backend health http://localhost:8080/health | `kubectl -n food-ordering port-forward svc/backend 8080:8080` |
| Metrics http://localhost:8080/actuator/prometheus | Same backend forward |
| Prometheus http://localhost:9090/targets | `kubectl -n food-ordering port-forward svc/prometheus 9090:9090` |
| Grafana http://localhost:3000/d/food-performance/food-ordering-application-performance | `kubectl -n food-ordering port-forward svc/grafana 3000:3000` |

Grafana user is `admin`. Retrieve the local password privately:
```bash
kubectl -n food-ordering get secret grafana-auth -o jsonpath='{.data.password}' | base64 -d; echo
```

Frontend also exposes NodePort 30080. For Minikube use `minikube service frontend -n food-ordering --url`. If an ingress controller is installed, apply `kubectl apply -f k8s/07-ingress.yaml` and configure `food.local` to resolve to its IP. A temporary CI cluster has no permanent public URL.

## Q1 — verification

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
curl -fsS http://localhost:8088/api/menu
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://localhost:8088/api/orders
curl -fsS http://localhost:8088/api/orders/RETURNED_ORDER_ID
```

Check that all Pods are Ready, the PVC is Bound, and that order retrieval returns the same data. Restart MySQL with `kubectl -n food-ordering rollout restart deployment/mysql`, wait for it to become ready and repeat the order retrieval to confirm persistence.

## Q2 — monitoring and alerting

Actuator + Micrometer Prometheus registry are included in the backend pom. The backend exports histogram buckets for the request timer. Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 15s.

| Panel | PromQL | Interpretation |
|---|---|---|
| Request rate | `sum(rate(http_server_requests_seconds_count[5m]))` | Average requests per second over 5 minutes. |
| p95 latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | Estimated 95th percentile duration in seconds. |
| 5xx rate | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Errors per second, not error percentage. Dashboard adds `or vector(0)` to show zero when no errors exist. |
| Backend scrape availability | `up{job="food-ordering-spring"}` | 1 when Prometheus can scrape the backend. No kube-state-metrics installed; this is a documented substitute, not a true Pod readiness metric. |

Dashboard JSON export is `grafana/dashboard.json`; Grafana datasource and alert rules are provisioned from YAML. Alert **Food API p95 latency above 1 second** evaluates every 30 seconds, waits 2 minutes and requires request rate above 0.1 req/s to avoid idle false alerts. No external notification is configured.

Run automated evidence capture on a local test cluster (close any existing forwards on these ports first):

```bash
npm install --no-save --no-package-lock playwright
npx playwright install chromium
DEMO_ALERT=1 bash scripts/verify.sh
```

This enables a lab-only capped delay on the menu endpoint, sends slow requests, records the Grafana alert evaluation and captures real screenshots, then disables the delay. Never enable this test option on an internet-facing service. The alert can take several minutes to transition. Check Grafana Alerting → Alert rules for the actual state; an empty/non-firing status is not proof of firing. For a normal smoke test without generated latency run `bash scripts/verify.sh`.

## Deliverables

- Dockerfiles: `frontend/Dockerfile`, `backend/Dockerfile`.
- Q1 manifests: `k8s/00-namespace.yaml` through `07-ingress.yaml`.
- Q2 monitoring manifests: `k8s/08-monitoring.yaml`, `prometheus/prometheus.yml`, `grafana/`.
- Automated build, deploy and evidence scripts: `scripts/`, `.github/workflows/deploy-and-monitor.yml`.
- Evidence: see the Actions run artifact or the local `evidence/` directory. Evidence is generated by the scripts, not fabricated.
- Submission: fork URL and PR URL plus downloaded evidence artifact on Moodle.

## Cleanup

Delete only the disposable lab cluster when finished: `kind delete cluster --name food-lab`. This removes the local cluster and its persistent volumes; preserve needed evidence/data first.
