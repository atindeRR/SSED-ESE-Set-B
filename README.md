# Campus Eats · AI316B Set B

**Danish Ahmad · 202401100400074**

[Student fork](https://github.com/danishmbox/SSED-ESE-Set-B) · [Question paper](QUESTION-PAPER.md) · [Kind run 50262585025](https://github.com/danishmbox/SSED-ESE-Set-B/actions/runs/50262585025)

The [cluster output](evidence/cluster.txt) shows seven ready pods in `food-ordering`. Two Angular replicas serve the UI through Nginx. NodePort 30080 exposes the frontend. Nginx forwards same-origin requests to `backend:8080`. Spring Boot stores orders in MySQL through `mysql.food-ordering.svc.cluster.local:3306`. Both internal Services use ClusterIP.

## Q1 · Build and deploy

Use Bash, Docker, Kind, kubectl, Python 3, OpenSSL and a cluster with a default StorageClass. From the extracted project root, run the commands below. To start from GitHub instead, clone the student fork and enter its directory first.

~~~bash
git clone https://github.com/danishmbox/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
~~~

The tested release uses [food-frontend](https://github.com/users/danishmbox/packages/container/package/food-frontend) and [food-backend](https://github.com/users/danishmbox/packages/container/package/food-backend) at tag `d8284696f3ac`. The workflow checked both [image digests](evidence/images.txt). For a local build without registry access, use the following commands.

~~~bash
export TAG=local
for app in frontend backend; do
  docker build -t "ghcr.io/danishmbox/food-$app:$TAG" "$app"
done
~~~

To publish a new version as the package owner, sign in to GHCR and use a fresh tag. Skip this step for local testing.

~~~bash
docker login ghcr.io -u danishmbox
export TAG="build-$(date +%s)"
for app in frontend backend; do
  docker tag "ghcr.io/danishmbox/food-$app:local" "ghcr.io/danishmbox/food-$app:$TAG"
  docker push "ghcr.io/danishmbox/food-$app:$TAG"
done
~~~

Deploy the images from the current shell on a fresh cluster.

~~~bash
kind create cluster --name food --wait 180s
kind load docker-image --name food "ghcr.io/danishmbox/food-frontend:$TAG" "ghcr.io/danishmbox/food-backend:$TAG"
bash scripts/deploy.sh
kubectl -n food-ordering get pods,svc,pvc
~~~

The [deployment script](scripts/deploy.sh) renders the [manifests](k8s/) and creates random credentials once. It preserves them across updates. The ConfigMap supplies database DNS, schema and port. MySQL mounts a 1 GiB PVC. Both app deployments set CPU and memory requests and limits. The backend checks /health for startup, readiness and liveness.

Run each port-forward in a separate terminal and keep it open. These URLs apply only while the cluster and forwards are running.

~~~bash
kubectl -n food-ordering port-forward svc/frontend 8080:80
kubectl -n food-ordering port-forward svc/backend 8082:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
~~~

Open [Campus Eats](http://localhost:8080), choose a menu item and check the confirmation. The API can also be tested through Nginx.

~~~bash
curl -fsS http://localhost:8080/health
curl -fsS http://localhost:8080/api/menu
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}' http://localhost:8080/api/orders
curl -fsS http://localhost:8082/actuator/prometheus | grep '^http_server_requests_seconds_bucket' | head
~~~

The [menu](evidence/01-menu.png) showed three items and the [browser order](evidence/02-order.png) succeeded. A separate [API order](https://github.com/danishmbox/SSED-ESE-Set-B/blob/54446236691a560eabe9263b94cc3e4e46a32b2d/evidence/order.json) for a ₹249 pizza retained the same UUID after the MySQL pod was replaced. See the [before and after SQL checks](https://github.com/danishmbox/SSED-ESE-Set-B/blob/54446236691a560eabe9263b94cc3e4e46a32b2d/evidence/persistence.txt) and [NodePort test](evidence/nodeport.txt).

## Q2 · Monitoring and alerting

[Prometheus](prometheus/prometheus.yml) scrapes Spring Boot Actuator and kube-state-metrics every five seconds. Both [targets](evidence/03-targets.png) were UP. Inspect [live targets](http://localhost:9090/targets) and the recorded [Micrometer samples](evidence/metrics.txt). Histogram buckets are enabled in [application.properties](backend/src/main/resources/application.properties).

Grafana provisions the [Prometheus data source](grafana/datasource.yaml), [dashboard](grafana/dashboard.json) and [alert](grafana/alert.yaml). Open [Food Ordering Application Performance](http://localhost:3000/d/food-performance) as admin. Retrieve the password locally in a private terminal and keep it out of screenshots.

~~~bash
kubectl -n food-ordering get secret food-credentials -o jsonpath='{.data.GF_SECURITY_ADMIN_PASSWORD}' | base64 -d
~~~

### Measurements during controlled traffic

Run each expression in [Prometheus](http://localhost:9090/graph). The values below are individual [query samples](https://github.com/danishmbox/SSED-ESE-Set-B/blob/54446236691a560eabe9263b94cc3e4e46a32b2d/evidence/queries.json) from run 50262585025, taken a few seconds apart. The test intentionally introduced latency and HTTP 503 responses.

| Panel | Observed | Interpretation |
|---|---:|---|
| [HTTP request rate](evidence/04-query-1.png) | 4.735 requests/s | Sum of per-second counter increases over five minutes, including probes |
| [P95 latency](evidence/04-query-2.png) | 1.737 s | Estimated 95th percentile from histogram bucket rates grouped by upper bound |
| [HTTP 5xx rate](evidence/04-query-3.png) | 0.154 errors/s | Server errors per second, not an error percentage |
| [Ready backend pods](evidence/04-query-4.png) | 1 | Number of backend pods reporting Ready |

~~~promql
sum(rate(http_server_requests_seconds_count[5m]))
~~~
~~~promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
~~~
~~~promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
~~~
~~~promql
sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})
~~~

The 5xx query may have no series until the first server error. The [Grafana export](evidence/dashboard-export.json) contains all four panels. The browser test checks for rendered panel and rule titles before saving the [dashboard](evidence/05-dashboard.png), [alert details](evidence/06-alert.png) and [rule list](evidence/07-rules.png).

### Alert demonstration

[Food Ordering P95 exceeds 1 second](http://localhost:3000/alerting/grafana/food-p95/view) evaluates every 10 seconds. The rule checks the Spring job at a minimum of one request per second, with a zero fallback when traffic is absent. The [evaluation history](https://github.com/danishmbox/SSED-ESE-Set-B/blob/54446236691a560eabe9263b94cc3e4e46a32b2d/evidence/evaluations.json) shows pending at 09:07:20 UTC and firing at 09:09:20 UTC on 18 December 2026. The [rule export](evidence/alert-rule.json) and [firing state](evidence/alert-status.json) record the threshold and result.

To repeat the test, run **Campus Eats on Kubernetes** in the fork's Actions tab on master. The workflow creates a disposable cluster, replaces its MySQL pod to test persistence and runs [browser checks](scripts/measure.py). Test-only routes return a 1.6-second response and a 503. Nginx blocks both routes and regular deployment disables them. Review the food-ordering-proof artifact, including the dashboard and alert images, before using it.

For a manual demonstration on the disposable cluster, keep TAG set, run the following and restart the backend port-forward after rollout. Watch Grafana while the requests run.

~~~bash
DEMO_PROBES=true bash scripts/deploy.sh
# Restart the backend port-forward in its own terminal before continuing.
for i in 1 2 3 4 5; do
  (for j in {1..135}; do curl -fsS http://localhost:8082/internal/slow >/dev/null; done) &
done
for j in {1..55}; do curl -s -o /dev/null http://localhost:8082/internal/error; sleep 4; done
DEMO_PROBES=false bash scripts/deploy.sh
~~~

When finished, stop the forwards. Only if the test data can be discarded, remove the disposable cluster with `kind delete cluster --name food`.
