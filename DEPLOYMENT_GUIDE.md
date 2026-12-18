# Deployment Guide

This guide covers local Compose and Kubernetes deployment for the supplied Angular, Spring Boot, and MySQL application. Commands use PowerShell. Do not put credentials in tracked files or paste them into screenshots.

## Local Docker Compose

1. Ensure the ignored root `.env` file has `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, and `MYSQL_ROOT_PASSWORD` set. `.env.example` shows the required key names.
2. Validate without printing the expanded configuration (which contains secrets):

   ```powershell
   docker compose config --quiet
   ```

3. Build and start the stack:

   ```powershell
   docker compose build
   docker compose up -d
   docker compose ps
   ```

4. Open the frontend at `http://localhost:8081`, Prometheus at `http://localhost:9090`, and Grafana at `http://localhost:3000`. Grafana's provisioned Prometheus data source uses the Compose service DNS name. The Compose Prometheus file scrapes `backend:8080`.
5. The database and Grafana use named volumes. They are intentionally retained by the instructions here.

The frontend image build context is `./frontend` and its runtime port is 80 (host 8081). The backend build context is `./backend` and its runtime port is 8080 (host 8082 in Compose). Nginx sends `/api/` and `/actuator/` traffic to the backend service.

## Kubernetes

### Prerequisites

- Docker Desktop (or another running Docker Engine) for image builds.
- `kubectl` and a reachable Kubernetes cluster. Minikube, Kind, or an existing cluster is suitable.
- A default StorageClass or another provisioner for the 1 GiB MySQL PVC. Without dynamic provisioning, create a suitable PV first.
- For the Ingress URL, an Ingress controller and a DNS/hosts entry for `food-ordering.local`. The frontend NodePort at 30080 is also configured.

Minikube v1.39.0 and kubectl v1.36.1 are installed, but there is no Minikube profile and no current Kubernetes context. At the last recorded resource check (2026-12-19), Windows had 7.77 GiB total RAM and about 1.52 GiB free; Docker Desktop was limited to 2 CPUs and about 2.84 GiB. No cluster was started because that left insufficient safe headroom. These are historical measurements; recheck available memory before any future cluster startup. The Docker daemon had no containers at its last check. Existing Docker volumes were preserved. The manifests use the verified Docker Hub images below. If Minikube cannot pull them directly, load the existing local tags with `minikube image load shikhzztom/food-backend:1.0.0` and `minikube image load shikhzztom/food-frontend:1.0.0`.

### Build images

The Kubernetes manifests already reference the verified Docker Hub tags `shikhzztom/food-backend:1.0.0` and `shikhzztom/food-frontend:1.0.0`. To rebuild from source, build local tags from the repository root:

```powershell
docker build -t food-backend:1.0.0 ./backend
docker build -t food-frontend:1.0.0 ./frontend
```

The images were pushed and verified with `docker pull`. To republish after rebuilding, tag and push them as follows:

```powershell
docker login
docker tag food-backend:1.0.0 shikhzztom/food-backend:1.0.0
docker tag food-frontend:1.0.0 shikhzztom/food-frontend:1.0.0
docker push shikhzztom/food-backend:1.0.0
docker push shikhzztom/food-frontend:1.0.0
```

Use Docker's interactive login prompt. Never put an access token or password in a command, manifest, or source file. The committed deployment manifests already use these two registry references. If either Docker Hub repository is private and Minikube cannot pull it, configure an image pull Secret before applying the workload manifests.

### Create cluster resources

The Secret manifest deliberately contains no credential values. Create it locally from the ignored `.env` file (whose keys match the Secret key names), then apply the other manifests:

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl create secret generic mysql-credentials -n food-ordering --from-env-file=.env --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
kubectl apply -f k8s/08-prometheus.yaml
kubectl get pods,svc,pvc -n food-ordering -w
```

The Secret creation command does not print its values; avoid adding `--dry-run=client -o yaml` without piping it to `kubectl apply`. If the PVC remains Pending, check the cluster StorageClass and provisioner. The database Service DNS is `mysql.food-ordering.svc.cluster.local`; the backend Service DNS is `backend.food-ordering.svc.cluster.local`.

### Access and smoke checks

For a portable local access path, forward the frontend Service:

```powershell
kubectl port-forward -n food-ordering service/frontend 8081:80
```

Then open `http://localhost:8081`. For Minikube, `minikube service frontend -n food-ordering --url` may return a NodePort URL. Ingress uses `food-ordering.local` and requires a working ingress controller plus local DNS/hosts setup.

Retrieve the menu and submit one demo order through the frontend's Nginx proxy:

```powershell
Invoke-RestMethod http://localhost:8081/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/orders -ContentType 'application/json' -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

Check the application health and metrics via a backend port-forward:

```powershell
kubectl port-forward -n food-ordering service/backend 8082:8080
Invoke-RestMethod http://localhost:8082/health
Invoke-RestMethod http://localhost:8082/actuator/health/readiness
Invoke-WebRequest http://localhost:8082/actuator/prometheus
```

## Monitoring

`prometheus/prometheus.yml` is the Kubernetes scrape configuration and targets the backend Service DNS in `food-ordering`. `prometheus/prometheus-compose.yml` is mounted by Compose and targets the Compose backend service name. The Grafana Prometheus data source and dashboard are provisioned from `grafana/provisioning` and `grafana/dashboards`.

Grafana dashboard: **Food Ordering Application Performance**. The p95 alert is provisioned from `grafana/provisioning/alerting/food-ordering-latency.yaml`; evaluation is every 1 minute, pending for 2 minutes, and it requires request rate above 0.1 requests/second as well as p95 above 1 second. Notification delivery is not configured.

The in-cluster Prometheus UI is available with `kubectl port-forward -n food-ordering service/prometheus 9091:9090`. To point the Compose Grafana instance at it, temporarily set the URL in `grafana/provisioning/datasources/prometheus.yaml` to `http://host.docker.internal:9091` and restart Grafana with `docker compose restart grafana`. Restore `http://prometheus:9090` for Compose-only monitoring. The Kubernetes Prometheus uses ephemeral `emptyDir` storage; its time series reset if that Pod is replaced.

For a controlled alert demonstration, clone the rule in Grafana and temporarily change the two test expressions to `vector(2)` (latency) and `vector(1)` (request rate). Keep the 2-minute pending period, wait for the clone to fire, capture the rule state, then delete the temporary clone. Do not modify the production rule for the demonstration. Restore nothing because the clone is separate.

See [PROMQL.md](PROMQL.md) for queries and verification details. See [AUDIT.md](AUDIT.md) for current evidence and outstanding checks. The original README is intentionally unchanged.
