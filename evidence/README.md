# Evidence capture checklist

Capture genuine output from the target machine after the corresponding action. Keep date/time and command visible where possible. Never replace a missing capture with fabricated output.

- Docker builds: `docker image ls` showing both app tags.
- Registry publication: Docker Hub repository pages or successful `docker push` output.
- Kubernetes: `kubectl get pods,svc,pvc -n food-ordering` showing ready workloads and a Bound PVC.
- UI: browser screenshot of the running frontend and a successful demo order.
- API: save outputs from `scripts/test-api.sh` (menu, order, health, metrics).
- Prometheus: Status → Targets showing backend UP; capture each of the three PromQL results.
- Grafana: dashboard screenshot with all four panels and Alerting → Alert rules showing rule evaluation.

The repository intentionally contains no screenshots because no live cluster deployment or external registry push has been performed here. The relevant screenshots and command output must be collected after deploying with your registry credentials and cluster.
