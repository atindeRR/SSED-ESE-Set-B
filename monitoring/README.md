# Food Ordering Monitoring

Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`. The backend exposes HTTP request histograms through the runtime setting in `k8s/05-backend.yaml`.

The Grafana dashboard is provisioned from `grafana/dashboards/food-ordering-dashboard.json`; its data source and latency alert are provisioned from `grafana/provisioning/`. The alert evaluates every 30 seconds, requires p95 API latency above 1 second for 2 minutes, and only evaluates when `/api/*` traffic exceeds 0.1 requests/second over 5 minutes. Health and metrics scrapes are excluded.

No kube-state-metrics Pod or Service was present in the cluster. The dashboard therefore contains the three application-metric panels only; kube-state-metrics was not installed.

Grafana is exposed by the NodePort Service on port `30030`. If the Docker Desktop NodePort is not reachable from the host, use:

```sh
kubectl port-forward -n monitoring service/grafana 30030:3000
```

The provisioned dashboard is available at `/d/food-ordering-performance/food-ordering-application-performance`. Anonymous access is read-only; the administrator password is held only in the Kubernetes Secret `grafana-admin`.
