# Deployment verification evidence

Cluster: Minikube (local), namespace: `food-ordering`

## Application

The frontend served the Campus Eats menu at `http://localhost:8081`. A successful demo order returned:

```text
Demo order received — FOOD-1797587626784
```

## Kubernetes pods and services

Current pods (`kubectl get pods -n food-ordering -o wide`):

```text
NAME                              READY   STATUS    RESTARTS   AGE     IP            NODE
backend-6fff87b6c6-4dz46          1/1     Running   0          27m     10.244.0.9    minikube
frontend-6dc99455bf-9z6qq         1/1     Running   0          39m     10.244.0.2    minikube
grafana-5c9cd987f8-r2nh5          1/1     Running   0          31m     10.244.0.7    minikube
mysql-6ff6664fd4-r8rlx            1/1     Running   0          9m19s   10.244.0.10   minikube
prometheus-65986c8b76-s6pd9       1/1     Running   0          31m     10.244.0.6    minikube
```

Services:

```text
backend      ClusterIP   10.104.4.240   8080/TCP
frontend     NodePort    10.106.149.221 80:30080/TCP
grafana      NodePort    10.110.86.34  3000:30300/TCP
mysql        ClusterIP   10.109.100.56 3306/TCP
prometheus   NodePort    10.97.70.26   9090:30090/TCP
```

PVC and PV after data-safe recovery:

```text
PVC mysql-pvc: Bound -> pvc-13a97502-4127-492e-9661-2882a170a916 (1Gi, RWO)
PV pvc-13a97502-4127-492e-9661-2882a170a916: Bound, reclaim policy Retain, claim mysql-pvc
```

Before recovery, a full MySQL dump was created at `work/mysql-backup.sql` (3.7 MB, local only and intentionally not committed). The MySQL pod was stopped before the original claim was allowed to finish deletion; the same original PV was rebound. MySQL and backend credential checks succeeded.

## Prometheus targets

Both scrape targets are up:

```text
food-ordering-backend: UP — http://10.244.0.9:8080/actuator/prometheus
prometheus: UP — http://localhost:9090/metrics
```

## PromQL results

Captured from Prometheus Graph UI:

```text
sum(rate(http_server_requests_seconds_count[5m]))
0.23859649122807017 req/s

histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
0.0162179744 seconds

sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
No series returned (no 5xx responses observed in the window)
```

## Grafana alert

`Food Ordering API p95 latency > 1s` is `Normal`, health `ok`, with 1m evaluation interval. Condition is p95 > 1s for 2m and minimum request rate >0.01 req/s. The controlled alert test fired at a temporary threshold; the original 1s threshold was restored.

## Screenshot evidence

Eight screenshots are stored in `evidence/screenshots/` and also included in the Moodle PDF appendix:

- Frontend menu with successful demo order
- Prometheus targets (backend and Prometheus both UP)
- Request rate, p95 latency, and 5xx PromQL outputs
- Grafana alert details and Normal status
- Grafana dashboard with live request rate and p95 charts
- Spring Boot `/actuator/prometheus` output

The 5xx query returned no series because no 5xx responses were observed. The optional readiness panel requires kube-state-metrics, which was unavailable in this cluster.
