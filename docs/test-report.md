# End-to-End Verification & Test Report

**Project:** Online Food Ordering System (SSED AI316B — Set B)  
**Environment:** macOS Apple Silicon (`arm64`), Docker Desktop `29.10.1`, Minikube `v1.39.0`, Kubernetes `v1.37.0`  
**Student:** Ananya Bharti (`202401100400035`)

---

## Summary of Test Results

| # | Test Case | Command / Endpoint | Observed Result | Status |
|---|---|---|---|---|
| 1 | Frontend Accessibility | `GET http://127.0.0.1:8081/` | HTTP `200`, Angular `Campus Eats` HTML served by Nginx | PASS |
| 2 | Menu Retrieval | `GET http://127.0.0.1:8081/api/menu` | HTTP `200`, returned 3 seeded MySQL items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`) | PASS |
| 3 | Demo Order Submission | `POST http://127.0.0.1:8081/api/orders` | HTTP `200`, returned `orderId` (`FOOD-1797583759378`, `FOOD-1797584466122`, `FOOD-1797584819355`) | PASS |
| 4 | Backend DB Connectivity | `GET http://127.0.0.1:8081/actuator/health` | HTTP `200`, `components.db.status = UP` (`MySQL`, `isValid()`) | PASS |
| 5 | MySQL Persistence | Deleted pod `mysql-546d6d868-g8q44`, verified replacement `mysql-546d6d868-vb9qw` | Order `FOOD-1797583759378` remained present in `orders` table via both `GET /api/orders` and `mysql` CLI | PASS |
| 6 | Kubernetes Pod Readiness | `kubectl get pods -n food-ordering` & `-n monitoring` | `backend`, `frontend`, `mysql`, `prometheus`, `grafana`, `kube-state-metrics` all `1/1 Running` (`0` restarts) | PASS |
| 7 | PVC Status | `kubectl get pvc -n food-ordering` | `mysql-pvc` `Bound` (`1Gi`, `RWO`, `standard`) | PASS |
| 8 | Prometheus Metrics Endpoint | `GET http://127.0.0.1:8081/actuator/prometheus` | HTTP `200`, `743` lines, includes `http_server_requests_seconds_bucket` | PASS |
| 9 | Prometheus Target UP | `GET http://127.0.0.1:9090/api/v1/targets` | `food-ordering-spring` (`backend-service.food-ordering.svc.cluster.local:8080/actuator/prometheus`) = `up`; `kube-state-metrics` = `up` | PASS |
| 10 | Three PromQL Queries | `GET http://127.0.0.1:9090/api/v1/query` | Q1 Request Rate: `2.084 req/s`; Q2 p95 Latency: `1.769 s` (under load); Q3 5xx Rate: `[]` (0 errors); Pod Ready: `1` | PASS |
| 11 | Grafana Dashboard Panels | `GET http://127.0.0.1:3000/api/dashboards/uid/food-ordering-perf` | Dashboard `Food Ordering Application Performance` verified with all 4 panels | PASS |
| 12 | Grafana Alert Rule | `python3 scripts/trigger_latency_alert.py 200` + `/api/prometheus/grafana/api/v1/rules` | Rule `High API Response Latency` transitioned `inactive` -> `pending` (`+20s`, `p95=1.750s`) -> `firing` (`+140s`, `p95=1.770s`, `health=ok`) after `528` slow requests | PASS |

---

## Key Raw Verification Logs

### Kubernetes Resources (`food-ordering` and `monitoring`)
```text
NAME                        READY   STATUS    RESTARTS   AGE
backend-69fb9895cb-njbqj    1/1     Running   0          29m
frontend-749c694969-rkbkl   1/1     Running   0          29m
mysql-546d6d868-vb9qw       1/1     Running   0          17m

NAME                                  READY   STATUS    RESTARTS   AGE
grafana-7cbcb9647c-mw4p6              1/1     Running   0          11m
kube-state-metrics-5dbbbbf649-m4hfx   1/1     Running   0          15m
prometheus-586d768855-f642p           1/1     Running   0          8m54s

NAME        STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
mysql-pvc   Bound    pvc-04585b09-a306-4568-9969-bddc9aef9a54   1Gi        RWO            standard
```

### MySQL Persistence After Pod Deletion
```text
pod "mysql-546d6d868-g8q44" deleted from food-ordering namespace
pod/mysql-546d6d868-vb9qw condition met
id	order_id	items_json	created_at
1	FOOD-1797583759378	[{"id":1,"name":"Margherita Pizza","price":249}]	2026-12-18 08:49:19
```

### Controlled Latency Alert Transition
```text
[+  0s] p95=0.0138s rps=0.171 | state=inactive health=ok lastEval=2026-12-18T09:03:00Z
[+ 20s] p95=1.750s  rps=0.352 | state=pending  health=ok lastEval=2026-12-18T09:03:30Z
[+120s] p95=1.770s  rps=2.838 | state=pending  health=ok lastEval=2026-12-18T09:05:00Z
[+140s] p95=1.770s  rps=2.829 | state=firing   health=ok lastEval=2026-12-18T09:05:30Z
```
