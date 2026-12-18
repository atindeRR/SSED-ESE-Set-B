# Campus Eats on Kubernetes

Kartik Upadhyay · 202501200400005 · AIML-3B  
SSED (AI316B), Set B

Campus Eats serves an Angular menu through Nginx. Nginx forwards browser requests to the Spring Boot service. A successful order returns an ID after MySQL commits the order. Prometheus scrapes Spring Boot and Grafana displays the results. The original question paper is in [EXAM.md](EXAM.md).

## Deploy

Use Docker, Kind, kubectl and Python 3. The published application images target Linux/amd64. Run these commands from the repository root using the submission branch.

```sh
git clone --branch campus-eats-deployment https://github.com/kartik3311/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
kind create cluster --name campus-eats
python scripts/make_credentials.py
kubectl --context kind-campus-eats apply -k .
kubectl --context kind-campus-eats -n food-ordering wait --for=condition=available deployment --all --timeout=10m
kubectl --context kind-campus-eats -n food-ordering get pods,svc,pvc
```

An existing cluster with a default StorageClass also works. Substitute its context in the commands. Kustomize builds the Secret from the locally generated `k8s/credentials.env`. Keep this file for the lifetime of the MySQL volume. MySQL initializes its users on the first boot. The frontend Service uses NodePort 30080. To use an installed Ingress controller, apply `k8s/07-ingress.yaml` and point `campus-eats.local` at the controller.

For local access, run each port-forward in its own terminal.

```sh
kubectl --context kind-campus-eats -n food-ordering port-forward svc/frontend 18080:80
kubectl --context kind-campus-eats -n food-ordering port-forward svc/prometheus 19090:9090
kubectl --context kind-campus-eats -n food-ordering port-forward svc/grafana 13000:3000
```

Open [Campus Eats](http://127.0.0.1:18080), click **Place demo order**, and look for an order ID. Open [Prometheus targets](http://127.0.0.1:19090/targets) and the [Grafana dashboard](http://127.0.0.1:13000/d/campus-eats/food-ordering-application-performance). Grafana uses the username `admin` and the generated `GRAFANA_ADMIN_PASSWORD` in the local credentials file. All three URLs refer to the computer running the port-forwards.

## Images and local builds

| Component | Registry tag | Package |
| --- | --- | --- |
| Angular and Nginx | `ghcr.io/kartik3311/campus-eats-frontend:set-b-v1` | [Frontend](https://github.com/users/kartik3311/packages/container/package/campus-eats-frontend) |
| Spring Boot | `ghcr.io/kartik3311/campus-eats-backend:set-b-v1` | [Backend](https://github.com/users/kartik3311/packages/container/package/campus-eats-backend) |

The [publishing run](https://github.com/kartik3311/SSED-ESE-Set-B/actions/runs/50254497110) builds both images from the fork, pushes the tags above, and publishes matching commit tags. To build and push to your own registry, set `REGISTRY` to your registry/owner prefix and sign in to it first.

```sh
docker build -t "$REGISTRY/campus-eats-backend:set-b-v1" backend
docker build -t "$REGISTRY/campus-eats-frontend:set-b-v1" frontend
docker push "$REGISTRY/campus-eats-backend:set-b-v1"
docker push "$REGISTRY/campus-eats-frontend:set-b-v1"
```

The recorded Kind run used locally built images while the registry downloads were in progress. To use this route on Linux/amd64, run the following after creating the cluster and generating credentials. Docker's image archive can be imported directly into Kind.

```sh
docker build -t campus-eats-frontend:local frontend
docker build -t campus-eats-backend:local backend
docker image save --platform linux/amd64 -o campus-eats-images.tar campus-eats-frontend:local campus-eats-backend:local
kind load image-archive campus-eats-images.tar --name campus-eats
kubectl --context kind-campus-eats apply -k .
kubectl --context kind-campus-eats -n food-ordering set image deploy/frontend frontend=campus-eats-frontend:local
kubectl --context kind-campus-eats -n food-ordering set image deploy/backend backend=campus-eats-backend:local
kubectl --context kind-campus-eats -n food-ordering wait --for=condition=available deploy --all --timeout=10m
```

For a Compose-only app demo, copy `.env.example` to `.env`, choose the MySQL passwords, and run `docker compose up --build -d`. The frontend uses the same local port 18080. Run Compose and the Kubernetes frontend port-forward at different times.

## Verify Q1

```sh
curl -fsS http://127.0.0.1:18080/api/menu
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://127.0.0.1:18080/api/orders
kubectl --context kind-campus-eats -n food-ordering exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT order_id,created_at FROM food_orders ORDER BY created_at DESC LIMIT 3"'
```

The backend uses the `mysql` Service DNS name and reads its password from the Secret. The application containers have CPU and memory requests and limits. The backend uses `/health` for startup, readiness and liveness probes. MySQL mounts a 1 GiB PVC at `/var/lib/mysql`. To repeat the persistence check on the demo cluster, record an order ID, run `kubectl -n food-ordering rollout restart deployment/mysql`, wait for the rollout to finish, and repeat the SQL query.

## Verify Q2

Prometheus scrapes `backend:8080/actuator/prometheus` every 15 seconds. Spring Boot exports request histogram buckets. To inspect the raw metrics after loading the menu, open [the metrics endpoint through Nginx](http://127.0.0.1:18080/actuator/prometheus).

The queries use a five-minute window and include the menu and order endpoints. Health probes and scrapes have separate URI labels.

**Request rate** measures completed API requests per second across both routes.

```promql
sum(rate(http_server_requests_seconds_count{job="food-ordering-spring",uri=~"/api/(menu|orders)"}[5m]))
```

**95th percentile latency** estimates the time in seconds within which 95% of API requests finished. Summing by bucket boundary combines the route histograms before calculating the quantile.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring",uri=~"/api/(menu|orders)"}[5m])))
```

**5xx rate** measures server-error responses per second. When the API has traffic but no 5xx series yet, the fallback reports zero.

```promql
sum(rate(http_server_requests_seconds_count{job="food-ordering-spring",uri=~"/api/(menu|orders)",status=~"5.."}[5m])) or (0 * sum(rate(http_server_requests_seconds_count{job="food-ordering-spring",uri=~"/api/(menu|orders)"}[5m])))
```

The fourth panel shows Prometheus scrape availability (`up`). This deployment uses standalone Prometheus and has no kube-state-metrics exporter. Use `kubectl get pods` for Kubernetes readiness. See the [dashboard JSON](monitoring/dashboard.json), [scrape configuration](prometheus/prometheus.yml) and [provisioned alert](monitoring/alert.yaml).

### Demonstrate the alert

Grafana evaluates the API p95 every 30 seconds. The rule fires after two continuous minutes above one second while aggregate API traffic is at least 0.1 requests/second. An empty traffic window yields Normal. A query execution failure has its own Error state.

With the frontend port-forward running against the same disposable Kind cluster, run:

```sh
python scripts/demo_latency.py --context kind-campus-eats
```

This four-minute test places real demo orders. A MySQL session repeatedly holds the demo order table's write lock for two seconds. Order inserts wait for the lock, and their response times appear in the application histogram. Watch the [Grafana rule](http://127.0.0.1:13000/alerting/grafana/campus-api-latency/view) progress from Normal to Pending to Firing. The rule recovers as slow samples leave the five-minute window or traffic falls below the minimum.

## Evidence

[Deployment, persistence, query results, dashboard and alert screenshots](evidence/README.md).
