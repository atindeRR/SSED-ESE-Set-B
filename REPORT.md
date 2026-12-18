# Campus Eats | Deployment & monitoring

The Angular storefront submitted a pizza order through Spring Boot. MySQL retained it after a pod replacement. Prometheus scraped the backend and Grafana fired the latency alert during a controlled delay.

11 of 11 live checks passed after the restart. The marks below identify rubric weights. The examiner assigns the grade.

|Area|Marks|Status|Outcome|
|---|---|---|---|
|Q1 • Images|10|Pass|Both multi-stage builds and local pushes verified.|
|Q1 • Deployment|26|Pass|Services 10, config 4, PVC 4, access 4, probes 4.|
|Q1 • Evidence|4|Pass|Browser order and retained database ID.|
|Q1 • Submission|4|Partial|Fork pushed. PR and Moodle reserved for student.|
|Q2 • Metrics|20|Pass|Target UP and three PromQL expressions executed.|
|Q2 • Dashboard|15|Pass|Four panels and live JSON export.|
|Q2 • Alert|10|Pass|Pending and Firing captured under load.|
|Q2 • Evidence|5|Pass|Configuration, screenshots and reproduction steps.|

The printed Q1 rows add to 44 despite the stated 50. Q2 totals 50. No extra marks have been assumed.

Use Ubuntu WSL2 from the repository root. The cluster is kind-setb and the namespace is food-ordering. Keep port forwarding active. The registry and browser URLs are local to this machine.

The first image preload failed on a missing digest. Direct pulls worked. Grafana rejected a 15-second rule interval, so the deployed rule uses 10 seconds. Pod readiness via kube-state-metrics was skipped because that exporter was absent.

The browser captures are live screenshots. Dark terminal figures render saved WSL output with repeated wait lines omitted. Measurements vary with the scrape time.

Fork • https://github.com/deepak409665/SSED-ESE-Set-B

# 01–02   Prepare the workspace

## 01  Check the engine

Open Ubuntu WSL2 in the repo. Verify the Docker server, Linux tools and free disk. Nginx runs in the frontend image.

```
docker info
export PATH="$HOME/setb316/bin:$PATH"
kind version && kubectl version --client
df -h /mnt/c
```

Why WSL2? It runs the Linux tools against Docker Desktop. No Vagrant or separate VM is required.

![01   Docker, Kind, the Ready node, default storage and Nginx.](evidence/environment.png)

## 02  Fork and inspect

Fork Set B on GitHub before cloning. On a fresh machine clone your fork. In this checkout verify origin and inspect the starter.

```
git remote -v
cat frontend/angular.json backend/pom.xml
cat frontend/nginx.conf
```

Angular calls /api on its own origin. Nginx forwards requests to backend:8080. Spring uses MySQL on port 3306.

![02   Fork origin and starter tree at the original revision.](evidence/source.png)

# 03–04   Build and connect

## 03  Build and push

Confirm the local registry responds. Run the two multi-stage builds and pushes. Keep their digests.

```
curl -f localhost:5000/v2/
bash lab/build.sh
```

Node compiles Angular and Nginx serves browser assets. Maven builds the JAR and a Java 17 runtime runs it. Build tools stay out of both final images.

![03   Both v1 digests and registry tag listings.](evidence/images.png)

## 04  Create the cluster

Connect the registry and wait for the dedicated node. Source the helper in each new shell.

```
bash lab/cluster.sh
source lab/env.sh
k get nodes
k get storageclass
```

Kind nodes have their own localhost. The containerd host mapping points the image tags to local-registry on the Docker network.

Image references are localhost:5000/setb-ui:v1 and localhost:5000/setb-api:v1. The registry must be running as local-registry before the cluster script connects it.

![04   The setb control plane uses Kubernetes v1.37.0.](evidence/environment.png)

# 05–06   Deploy and route

## 05  Deploy the tiers

Apply namespace, configuration, credentials, PVC and workloads in sequence. Run the script, then inspect the services.

```
bash lab/deploy.sh
k get pods,svc,pvc
k get configmap,secret
```

A ConfigMap holds host, database and port. A generated Secret supplies passwords. The PVC survives MySQL pod replacement. Never photograph secret values.

![05   All five workloads after monitoring was added. MySQL has a Bound claim.](evidence/cluster.png)

## 06  Explain routing

Inspect the backend probes and limits. Start forwarding in a dedicated terminal and leave it open.

```
cat k8s/05-backend.yaml
bash lab/forward.sh app
```

Readiness removes unhealthy endpoints. Liveness restarts a stuck container. Startup protects slow initialization. NodePort 30080 exposes the UI. Forwarding avoids host port conflicts.

![06   Backend resource requests, limits and health checks.](evidence/probes.png)

# 07   Order from the browser

## 07  Place an order

Open Campus Eats. Capture the menu, click Place demo order once, then record the returned FOOD ID.

```
http://127.0.0.1:18080/
curl http://127.0.0.1:18080/api/menu
```

An HTTP 200 and matching database row demonstrate the complete path through Angular, Nginx, Spring and MySQL.

![07A   Angular loaded three menu entries.](evidence/menu.png)

![07B   The UI displayed the new FOOD identifier. The response was HTTP 200.](evidence/order.png)

# 08–09   Check storage and metrics

## 08  Verify storage

From another WSL shell check a stored order before and after replacing only the lab MySQL pod. Expect a brief database interruption.

```
bash lab/persistence.sh
```

The Deployment creates a new pod. It mounts the same claim and reads the original row. Deleting the cluster can destroy that volume.

![08   New pod name, identical order ID.](evidence/persistence.png)

## 09  Collect metrics

Check the histogram and deploy both monitoring services. Stop the app forwards with Ctrl+C. Run bash lab/forward.sh in that terminal to expose all four services.

```
curl -s localhost:18081/actuator/prometheus | grep seconds_bucket | head
bash lab/monitor.sh
```

Actuator exposes metrics. Micrometer publishes cumulative histogram buckets for estimating percentiles.

![09   The health endpoint and Micrometer histogram buckets.](evidence/metrics.png)

# 10–11   Inspect traffic

## 10  Check the target

Open Prometheus Targets and allow two or more 15-second scrapes. Generate some normal menu requests.

```
http://127.0.0.1:19090/targets
for i in {1..30}; do curl -s localhost:18080/api/menu; sleep 1; done
```

UP means Prometheus can scrape backend:8080/actuator/prometheus over the Kubernetes Service.

![10   Prometheus reported one of one target UP.](evidence/targets.png)

## 11  Measure traffic

Paste into Prometheus Graph and click Execute in Table view.

```
sum(rate(http_server_requests_seconds_count[5m]))
```

rate converts each cumulative count to requests per second over five minutes. sum combines all labels, including probes.

![11   During the test, the table showed about 0.224 requests per second.](evidence/query1.png)

# 12–13   Interpret the queries

## 12  Measure latency

Execute the histogram query and keep the bucket boundary label.

```
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

The p95 estimates the time in seconds within which 95% of requests finished. Sum bucket rates by le before taking the quantile.

![12   Estimated p95 was 1.734 seconds during the controlled delay.](evidence/query2.png)

## 13  Count server errors

Execute the required expression. With no 5xx series, use the fallback shown in the dashboard.

```
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

This is errors per second, not a percentage. An empty vector means no matching series. The dashboard returns zero only when the total request series exists.

![13A   The required query returned an empty vector.](evidence/query3.png)

![13B   Adding or (0 * total request rate) returned zero.](evidence/fallback.png)

# 14   Food Ordering Application Performance

## 14  Read the dashboard

Open Grafana and sign in as admin with the locally generated password. View Food Ordering Application Performance and export JSON. Keep the password out of screenshots.

```
http://127.0.0.1:13000/d/food/
source lab/env.sh
k get secret grafana-admin -o jsonpath='{.data.password}' | base64 -d
```

The four panels show traffic, p95, 5xx and scrape availability. up measures scrape success. Pod readiness needs kube-state-metrics, absent here.

![14   The dashboard shows traffic, latency, server errors and scrape availability.](evidence/dashboard.png)

The panel at bottom right changes from zero to one as the target becomes reachable. The error panel stayed at zero. The p95 panel rose as the delay test began. The live export is evidence/export.json. The source for provisioning is grafana/dashboard.json.

# 15   Prove the alert fires

## 15  Trigger the alert

Open Alerting → Alert rules. Start the delay test, watch Pending, then capture Firing. Let the script finish.

```
bash lab/alert-test.sh
http://127.0.0.1:13000/alerting/grafana/foodslow/view
```

The rule checks every 10 seconds. It requires p95 above 1 second for 2 minutes and at least 0.1 requests/s. The test adds 1.5 seconds to menu calls. Allow five minutes for old samples to expire.

![15A   Pending during the hold period.](evidence/rule-pending.png)

![15B   Firing after 120 seconds. The Grafana API also recorded state firing.](evidence/rule-firing.png)

# 16   Review the submission

## 16  Finish and submit

Recheck results and evidence. Commit and push. Create the instructor PR with name, roll number, setup, URLs and outcomes. Submit both links and files on Moodle.

```
python3 lab/check.py
git status
git log -3 --oneline
```

Local URLs require a running cluster and forwards. The examiner must reproduce them locally. A fork alone does not satisfy the PR requirement.

The practice run ends with the pushed fork. For the exam, include your own name and roll number in the PR. Add the repository and PR URLs to Moodle along with the required project and evidence files.

evidence/results.json  •  Final checks after MySQL replacement

evidence/order.json  •  Browser POST response

evidence/under-load.json  •  PromQL samples during the test

evidence/rules-firing.json  •  Grafana evaluation and two-minute hold

prometheus/prometheus.yml  •  Backend scrape job

grafana/alerts.yaml  •  Threshold and minimum traffic condition

README.md  •  Setup, access URLs and troubleshooting

![Final check   The order survived replacement of the MySQL pod.](evidence/persistence.png)
