# Submission Audit & Checklist — SSED ESE (AI316B) Set B

**Student Name:** Krishnam  
**University Roll Number:** `202401100400110`  
**Forked Repository:** https://github.com/xooxanime/SSED-ESE-Set-B  
**Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/58

---

## Final Marking Scheme Audit (100 Marks)

### Question 1 — Docker and Kubernetes (50 Marks)

| Requirement | Marks | Status | Evidence | File Path |
|---|---:|---|---|---|
| Dockerfiles and multi-stage builds | 6 | VERIFIED | Multi-stage Maven+Temurin backend & Node+Nginx frontend built cleanly | `backend/Dockerfile`, `frontend/Dockerfile`, `backend/.dockerignore`, `frontend/.dockerignore` |
| Image tagging and registry push | 4 | VERIFIED | Pushed & verified `:v1` tags on Docker Hub (`krishnav2104`) | `screenshots/02-docker-images.png`, `screenshots/03-dockerhub-frontend.png`, `screenshots/04-dockerhub-backend.png` |
| Namespace, Deployments, and Services | 10 | VERIFIED | `food-ordering` namespace; `mysql`, `backend`, `frontend` Deployments & Services Running/Ready | `k8s/00-namespace.yaml`, `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` |
| ConfigMap and Secret | 4 | VERIFIED | `food-ordering-config` (7 keys) & locally generated `food-ordering-secret` (template only in Git) | `k8s/01-configmap.yaml`, `k8s/02-secret.yaml`, `scripts/generate-k8s-secret.ps1`, `screenshots/10-configmap-secret.png` |
| MySQL PVC and persistence | 4 | VERIFIED | `mysql-pvc` `Bound` (`1Gi`, `standard` StorageClass); MySQL `menu_items` & `orders` verified | `k8s/03-database-pvc.yaml`, `backend/src/main/java/edu/lab/food/MenuController.java`, `screenshots/09-pvc-bound.png` |
| Ingress/NodePort and connectivity | 4 | VERIFIED | Frontend NodePort `30081`, Ingress manifest, Nginx reverse proxy to `backend:8080`, port-forward `8088` | `k8s/06-frontend.yaml`, `k8s/07-ingress.yaml`, `frontend/nginx.conf`, `screenshots/07-kubernetes-services.png` |
| Resource limits and health probes | 4 | VERIFIED | CPU/memory requests & limits on all Deployments; `/health` readiness & liveness probes passing | `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml`, `screenshots/13-backend-health.png` |
| Demonstration and deployment evidence | 4 | VERIFIED | End-to-end UI menu load, demo order `FOOD-...` persisted in MySQL, Pod/Service outputs captured | `screenshots/11-frontend-menu.png`, `screenshots/12-successful-order.png`, `VERIFICATION.md` |
| Documentation quality | 4 | VERIFIED | Complete README, Mermaid architecture diagram, preserved question paper, DOCX/PDF reports | `README.md`, `docs/QUESTION_PAPER.md`, `SSED_ESE_Set_B_Report.docx`, `SSED_ESE_Set_B_Report.pdf` |

### Question 2 — Monitoring and Alerting (50 Marks)

| Requirement | Marks | Status | Evidence | File Path |
|---|---:|---|---|---|
| Spring Boot Actuator and Prometheus metrics | 6 | VERIFIED | `/actuator/prometheus` exposing `http_server_requests_seconds_count` & `_bucket` histograms | `backend/pom.xml`, `backend/src/main/resources/application.properties`, `screenshots/14-actuator-prometheus.png` |
| Prometheus configuration and target | 6 | VERIFIED | `monitoring/prometheus` scraping `backend.food-ordering.svc.cluster.local:8080`; target `UP` | `prometheus/02-prometheus-configmap.yaml`, `prometheus/03-prometheus-deployment.yaml`, `screenshots/15-prometheus-target-up.png` |
| Three PromQL queries and interpretation | 8 | VERIFIED | Executed Query 1 (`0.6256 req/s`), Query 2 (`0.0288 s`), Query 3 (`0.0338 req/s`) with real traffic | `PROMQL.md`, `scripts/generate-traffic.ps1`, `screenshots/16-promql-request-rate.png`, `screenshots/17-promql-p95-latency.png`, `screenshots/18-promql-5xx-errors.png` |
| Grafana data source and dashboard | 15 | VERIFIED | Prometheus datasource (`200 OK`), 4-panel dashboard `Food Ordering Application Performance` (`kube-state-metrics` Panel 4 included) | `grafana/01-grafana-datasource-configmap.yaml`, `grafana/food-ordering-dashboard.json`, `screenshots/19-grafana-datasource.png`, `screenshots/20-grafana-dashboard.png` |
| Alert rule and demonstration | 10 | VERIFIED | `High Backend P95 Response Latency` (`>1s`, `for: 2m`, `30s` eval, `>=0.1 req/s` guard) verified `Normal -> Pending -> Firing -> Recovered` | `grafana/food-ordering-alert-rule.json`, `screenshots/21-grafana-alert-rule.png`, `screenshots/22-alert-pending.png`, `screenshots/23-alert-firing.png`, `screenshots/23b-alert-recovered.png` |
| Documentation and evidence | 5 | VERIFIED | All deliverables, exports, screenshots, verification log, and academic reports ready | `README.md`, `VERIFICATION.md`, `SUBMISSION.md`, `SSED_ESE_Set_B_Report.pdf` |

**Total Audited Marks:** **100 / 100 VERIFIED**

---

## Viva Quick-Restart & Demonstration Commands

```powershell
# 1. Start WSL cluster keepalive (if WSL stopped)
wsl -d Ubuntu -e bash -c "docker start ssed-lab-control-plane; kubectl get nodes"

# 2. Verify all Pods in food-ordering and monitoring
kubectl get pods -n food-ordering -o wide
kubectl get pods -n monitoring -o wide

# 3. Start port-forwards in separate terminals
kubectl port-forward -n food-ordering svc/frontend 8088:80 --address 127.0.0.1
kubectl port-forward -n monitoring svc/prometheus 9091:9090 --address 127.0.0.1
kubectl port-forward -n monitoring svc/grafana 3003:3000 --address 127.0.0.1

# 4. Trigger live demo traffic & controlled latency test
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode normal -Count 30
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode errors -Count 10
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode latency -DurationSeconds 170
```

---

## Moodle Submission Checklist

- [x] Forked GitHub Repository URL: https://github.com/xooxanime/SSED-ESE-Set-B
- [x] Open GitHub Pull Request URL: https://github.com/atindeRR/SSED-ESE-Set-B/pull/58
- [x] Docker Hub Frontend URL: https://hub.docker.com/r/krishnav2104/food-ordering-frontend
- [x] Docker Hub Backend URL: https://hub.docker.com/r/krishnav2104/food-ordering-backend
- [x] Completed source code, Dockerfiles, Kubernetes manifests, Prometheus config, Grafana exports
- [x] Verified screenshots (`screenshots/01` through `25`)
- [x] Academic Report (`SSED_ESE_Set_B_Report.docx` and `SSED_ESE_Set_B_Report.pdf`)
- [x] Clean Submission ZIP (`SSED-ESE-Set-B-Submission.zip`)
