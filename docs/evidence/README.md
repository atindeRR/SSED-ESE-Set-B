# Submission Evidence Checklist

Place your captured screenshots and command output captures in the corresponding folders below before final Moodle/GitHub submission.

| Folder | Required Evidence | Status |
|---|---|---|
| `01-docker/` | `docker build` / `docker compose ps` output, Docker Hub pushed image tags (`backend` & `frontend`) | Pending user capture |
| `02-kubernetes/` | `kubectl get pods,svc,pvc -n food-ordering` showing all Pods `Running`/`Ready` and PVCs `Bound` | Pending user capture |
| `03-application/` | Browser screenshot of **Campus Eats** UI showing menu items and `Demo order received — FOOD-...` response | Pending user capture |
| `04-prometheus/` | Prometheus `/targets` showing `food-ordering-backend` `UP`, plus PromQL query screenshots (Request Rate, P95 Latency, 5xx Rate) | Pending user capture |
| `05-grafana-dashboard/` | Grafana **Food Ordering Application Performance** dashboard screenshot showing all 4 panels with live data | Pending user capture |
| `06-grafana-alert/` | Grafana **High P95 API Latency** alert rule configuration and evaluation state screenshot (Normal / Pending / Firing) | Pending user capture |
