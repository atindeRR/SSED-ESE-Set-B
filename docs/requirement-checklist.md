# Examination requirement mapping

The original paper is preserved in [examination-original.md](examination-original.md).
Marks below are allocations, not claimed scores. Implementation is subject to executed verification.

| Question / criterion | Marks | Implementation | Required evidence |
|---|---:|---|---|
| Q1 Dockerfiles and builds | 6 | Multi-stage Angular/Nginx and Maven/Java images | Successful build logs and image inspection |
| Q1 tagging and registry push | 4 | Version 1.0.0; build/push script | Actual registry digest and URLs |
| Q1 namespace, Deployments, Services | 10 | Application manifests | Ready pods and Service output |
| Q1 ConfigMap and Secret | 4 | ConfigMap; generated Secret via deployment script | Metadata only; never credential values |
| Q1 MySQL PVC and persistence | 4 | PVC, Recreate strategy, persistence script | Bound claim and marker survives new pod UID |
| Q1 exposure and connectivity | 4 | NodePort, optional Ingress, Nginx API proxy | Browser and API responses |
| Q1 resources and probes | 4 | CPU/memory and database-aware health probes | Rendered resources and Ready pods |
| Q1 demonstration and evidence | 4 | Menu selection and demo orders | Genuine screenshots and responses |
| Q1 documentation and submission | 4 | README, editable report, PDF, fork and PR | Actual submission URLs |
| Q2 Actuator / metrics | 6 | Micrometer histogram with 1-second bucket | Live metrics endpoint |
| Q2 scrape and targets | 6 | Pod discovery, namespace RBAC | Both backend pods UP |
| Q2 three queries | 8 | Exact paper queries plus API-filtered dashboard queries | Saved live query results and screenshots |
| Q2 Grafana dashboard | 15 | Provisioned datasource, four panels, kube-state-metrics | Live dashboard and JSON export |
| Q2 alert | 10 | P95 > 1s, 2 minutes, > 0.1 req/s guard, 15s evaluation | Normal, Pending, Firing, Recovery |
| Q2 documentation and evidence | 5 | Reproduction scripts and verification report | Executed results and captured output |
| **Total** | **100** | | |
