# Campus Kitchen | SSED AI316B · Set B

Sankalp Saxena · 202401100400164 · CSE (AI & ML) · C

The Angular client calls Nginx on the same origin. Nginx forwards /api/ to the Spring Boot service on port 8080. POST /api/orders stores the submitted items and a UUID in MySQL before returning the confirmation. MySQL uses a 1 GiB ReadWriteOnce claim and Recreate deployment strategy.

## 1. Build locally

The intended Docker Hub destinations are [food-frontend](https://hub.docker.com/r/sankalp2111/food-frontend) and [food-backend](https://hub.docker.com/r/sankalp2111/food-backend). The image namespace is already set to sankalp2111. Use a new tag for changed images. The local test used imported images. Registry publication and the instructor pull request are pending.

~~~powershell
docker build -t sankalp2111/food-frontend:set-b-v1 frontend
docker build -t sankalp2111/food-backend:set-b-v1 backend

~~~

## 2. Deploy

Use PowerShell, kubectl and a cluster with a default StorageClass. For the Docker Desktop lab, run the first command once on a new machine. On the original machine reuse the existing sankalp-setb container with `docker start sankalp-setb`. The lab is already provisioned there. Skip setup.ps1 for that cluster because the ZIP intentionally excludes its original credentials. Removing the container risks losing the local database. For another cluster skip this block and select its context.

~~~powershell
docker run -d --privileged --name sankalp-setb -p 127.0.0.1:17443:6443 -p 127.0.0.1:31080:30080 -p 127.0.0.1:31090:30090 -p 127.0.0.1:31300:30300 rancher/k3s:v1.31.5-k3s1 server --disable traefik --disable metrics-server --disable servicelb
# Once the server has started, run these lines in each new shell
$env:KUBECONFIG = "$env:TEMP/sankalp-setb.yaml"
(docker exec sankalp-setb cat /etc/rancher/k3s/k3s.yaml) -replace '127.0.0.1:6443','127.0.0.1:17443' | Set-Content $env:KUBECONFIG -Encoding ascii
kubectl get nodes
~~~

On a fresh local K3s cluster, import the two application images built in step 1. MySQL, Grafana and Prometheus also need to be accessible to the cluster. If Docker Hub rate-limits a pull, wait for the limit to reset or import the same official tags from a local cache.

~~~powershell
foreach ($name in 'frontend','backend') {
  $image = "sankalp2111/food-${name}:set-b-v1"
  docker save -o "$env:TEMP/sankalp-$name.tar" $image
  docker cp "$env:TEMP/sankalp-$name.tar" "sankalp-setb:/tmp/$name.tar"
  docker exec sankalp-setb ctr -n k8s.io images import "/tmp/$name.tar"
}
./setup.ps1
kubectl -n food-ordering get pods,svc,pvc
~~~

setup.ps1 creates k8s/secret.env once, then runs `kubectl apply -k .`. Keep this ignored file private and retain it for the life of the MySQL volume. Kustomize generates the actual Secret from it. 02-secret.yaml documents its keys only. Apply the root directory with Kustomize, never individual templates. The ConfigMap supplies database host, database name, user and server port. The backend has startup, readiness and liveness probes on /health. Check for five Ready pods and a Bound claim. Diagnose failures with `kubectl -n food-ordering describe pods` and `kubectl -n food-ordering logs deployment/backend`.

These NodePorts are for an isolated lab. Limit access to localhost. On clusters without local NodePort routing use separate shells with `kubectl -n food-ordering port-forward svc/frontend 31080:80`, `svc/prometheus 31090:9090` and `svc/grafana 31300:3000` using the same command prefix.

## 3. Verify Q1

Open [Campus Kitchen](http://127.0.0.1:31080), select Place demo order and check for a FOOD- identifier. The same requests through the frontend proxy can be tested in PowerShell.

~~~powershell
$menu = Invoke-RestMethod http://127.0.0.1:31080/api/menu
$menu
Invoke-RestMethod http://127.0.0.1:31080/api/orders -Method Post -ContentType application/json -Body (@{items=@($menu[0])} | ConvertTo-Json -Depth 4)
kubectl -n food-ordering exec deployment/frontend -- wget -qO- http://backend:8080/health
kubectl -n food-ordering exec deployment/frontend -- wget -qO- http://backend:8080/actuator/prometheus | Select-String http_server_requests_seconds_bucket
~~~

See [deployment output](evidence/cluster.txt), [browser confirmation](evidence/order.png) and [database comparison](evidence/persistence.txt).

## 4. Monitor Q2

[Prometheus targets](http://127.0.0.1:31090/targets) should show food-ordering-spring UP. Prometheus scrapes the backend service every 5 seconds. [Grafana](http://127.0.0.1:31300/d/food-performance) uses admin and GF_SECURITY_ADMIN_PASSWORD from k8s/secret.env. Its data source, dashboard and rule are provisioned at startup. Metrics history is ephemeral. Reproduce the following queries in [Prometheus](http://127.0.0.1:31090/graph).

~~~promql
sum(rate(http_server_requests_seconds_count[5m]))
~~~
Mean completed requests per second across all routes, including probes and scrapes.

~~~promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
~~~
Estimated 95th percentile in seconds. Summing by upper bound preserves histogram buckets. The explicit 1 s bucket aligns with the alert threshold.

~~~promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
~~~
Server errors per second. The fallback displays zero when no 5xx series exists. Check the target separately to distinguish missing telemetry. The fourth panel uses `up{job="food-ordering-spring"}` for scrape availability. This cluster has no kube-state-metrics. Use kubectl for pod readiness.

## 5. Exercise the Grafana rule

Run `python test-alert.py` with Python 3 and the same kubeconfig in an isolated lab. This temporarily rolls out DEMO_SLOW=true and sends three concurrent requests to a 1.5-second test handler for four minutes. Watch [the rule](http://127.0.0.1:31300/alerting/grafana/food-latency/view). Every 10 s Grafana checks that p95 exceeds 1 s and non-probe, non-scrape traffic exceeds 0.1 requests/s. Both conditions must hold for two minutes. No data maps to OK. The script removes the flag on exit. If interrupted forcibly, run `kubectl -n food-ordering set env deployment/backend DEMO_SLOW-`. Allow the five-minute window to clear.

[Dashboard export](evidence/dashboard-export.json) · [Dashboard](evidence/dashboard.png) · [Alert](evidence/alert.png) · [Target](evidence/target.png) · [Queries and HTTP metrics](evidence/) · [Original assignment](ASSIGNMENT.md)



## 6. Publish from the owner's accounts

The local package includes the app, evidence and report. No login, registry push or PR is bundled. Use a separate machine or dedicated login for Sankalp. Check both account names first. Keep k8s/secret.env and all kubeconfigs private.

~~~powershell
docker login -u sankalp2111
docker push sankalp2111/food-frontend:set-b-v1
docker push sankalp2111/food-backend:set-b-v1
gh auth status
cd ..
git clone https://github.com/Sankalpkiet/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
git remote add upstream https://github.com/atindeRR/SSED-ESE-Set-B.git
git fetch upstream master
git merge --ff-only upstream/master
~~~

Copy the contents of the ZIP's project folder into this clone. Review the diff, including any instructor updates since the lab. Confirm your Git author identity and that the active GitHub account is Sankalpkiet.

~~~powershell
git add README.md ASSIGNMENT.md .gitignore backend frontend k8s prometheus grafana kustomization.yaml setup.ps1 test-alert.py
git diff --cached --stat
git commit -m "Package Campus Kitchen and deploy with monitoring"
git add evidence screenshots
git commit -m "Record database persistence and latency alert checks"
git push origin master
gh pr create --repo atindeRR/SSED-ESE-Set-B --head Sankalpkiet:master --base master --title "Set B | Sankalp Saxena | 202401100400164" --body-file ../PR-description.md
~~~

Use the resulting PR URL and the fork URL for Moodle. Check mergeability on GitHub before submitting.

