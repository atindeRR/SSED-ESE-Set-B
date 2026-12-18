# Deployment and Monitoring of an Online Food Ordering System Using Kubernetes

**Tanya Yadav · 202401100400197 · CSEAIML · Section C**
KIET Group of Institutions · Software Engineering and DevOps (AI316B) · ESE · EVENING · SET B

## Architecture

```mermaid
flowchart LR
 Browser -->|NodePort or local tunnel| Nginx[Angular on Nginx]
 Nginx -->|/api/| API[Spring Boot]
 API -->|mysql:3306| MySQL --> PVC[2 GiB PVC]
 Grafana -->|PromQL| Prometheus -->|/actuator/prometheus| API
```

The supplied Campus Eats client reads the three-item menu and posts a selected item. The backend persists demo orders in MySQL. The browser stays on the frontend origin. Only Nginx resolves the backend Service.

| Path | Contents |
|---|---|
| frontend/ | Angular 18.2, npm lockfile, Node 20 build and unprivileged Nginx 1.27 runtime |
| backend/ | Spring Boot 3.3.5, Maven 3.9, Java 17, JDBC schema and Micrometer |
| k8s/ | Namespace, settings, storage, Deployments and Services |
| scripts/deploy.ps1 | Secret generation and ConfigMap provisioning |
| prometheus/ | Prometheus 3.4.1 configuration and [queries](prometheus/queries.md) |
| grafana/ | Grafana 11.6.2 provisioning and [dashboard](grafana/dashboards/food-ordering-performance.json) |
| submission/ | [Word report](submission/202401100400197_ESE_EVENING_SET_B_CSEAIML_SEC_C_TANYA_YADAV.docx) and [evidence index](submission/evidence/README.md) |

## Build and publish

Use Docker Desktop with Linux containers, PowerShell 7.4+, kubectl, and a local Kubernetes cluster with dynamic storage. The test environment used Docker 29.9.3, Kind with Kubernetes 1.32.2 and kubectl 1.36.1. Use a kubectl client matching the cluster version when setting up a fresh environment.

[Frontend on Docker Hub](https://hub.docker.com/r/tanya2807/food-ordering-frontend) · [Backend on Docker Hub](https://hub.docker.com/r/tanya2807/food-ordering-backend)

```powershell
docker build -t tanya2807/food-ordering-frontend:ese197 frontend
docker build -t tanya2807/food-ordering-backend:ese197 backend
docker login
docker push tanya2807/food-ordering-frontend:ese197
docker push tanya2807/food-ordering-backend:ese197
```

Only the registry owner should publish these tags. To use another account, change both tags and the image fields in k8s/05-backend.yaml and k8s/06-frontend.yaml. For an optional Compose run, copy .env.example to .env, set the database user and two distinct passwords locally and run `docker compose up --build`. Compose serves http://127.0.0.1:8088 and omits monitoring.

## Deploy on Kubernetes

Run from the repository root. For a new Kind environment run `kind create cluster --name food` first. To reuse the examination cluster in a new shell run `kind export kubeconfig --name ssed-ese`. Confirm the intended context before applying.

```powershell
kubectl config current-context
kubectl get storageclass
./scripts/deploy.ps1
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get deploy,configmap -n food-ordering
kubectl rollout status deploy/backend -n food-ordering --timeout=5m
kubectl logs deploy/backend -n food-ordering --tail=25
```

The script generates db-login and grafana-login in memory and sends Secret manifests to kubectl over stdin. It retains existing credentials on reruns. Keep the database Secret paired with the PVC. The mysql-data claim mounts at /var/lib/mysql in a single MySQL 8.4 Pod. The frontend uses an allocated NodePort. On Docker Desktop, use the following loopback tunnels in separate terminals. These addresses work only on the local machine while the tunnels run.

```powershell
kubectl port-forward -n food-ordering svc/frontend 18080:80
kubectl port-forward -n food-ordering svc/backend 18081:8080
kubectl port-forward -n food-ordering svc/prometheus 19090:9090
kubectl port-forward -n food-ordering svc/grafana 13000:3000
```

## Verify the application

Open http://127.0.0.1:18080 and click **Place demo order**. Compare the FOOD identifier with the saved MySQL row. The following commands place one additional order through Nginx.

```powershell
Invoke-RestMethod http://127.0.0.1:18081/health
Invoke-RestMethod http://127.0.0.1:18081/actuator/health
$menu = Invoke-RestMethod http://127.0.0.1:18080/api/menu
$body = @{items=@($menu[0])} | ConvertTo-Json -Depth 5
Invoke-RestMethod http://127.0.0.1:18080/api/orders -Method Post -ContentType application/json -Body $body
kubectl exec -n food-ordering deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT order_id,items FROM demo_orders ORDER BY created_at DESC LIMIT 3"'
```

## Monitor traffic

Inspect http://127.0.0.1:18081/actuator/prometheus and http://127.0.0.1:19090/targets. Prometheus scrapes backend:8080 every 15 seconds. Generate traffic with `1..120 | ForEach-Object { Invoke-RestMethod http://127.0.0.1:18080/api/menu | Out-Null; Start-Sleep -Milliseconds 400 }`. Wait for at least two scrapes and run the [three queries](prometheus/queries.md) at http://127.0.0.1:19090/query.

Grafana at http://127.0.0.1:13000 uses admin and the generated password. Transfer it locally without printing it, paste it into the login form and clear the clipboard immediately afterwards.

```powershell
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String((kubectl get secret grafana-login -n food-ordering -o jsonpath='{.data.GRAFANA_PASSWORD}'))) | Set-Clipboard
# After signing in
Set-Clipboard -Value ''
```

Open **Food Ordering Application Performance**. The provisioned data source UID is foodprom. To import on a fresh Grafana instance, provision this data source first, then choose Dashboards → New → Import and upload the JSON. The fourth panel shows scrape availability. Use kubectl for Pod readiness because kube-state-metrics is absent.

Under Alerting → Alert rules, inspect **Food API p95 above one second**. Every 30 seconds the rule checks p95 > 1 second and at least 1 request/s over five minutes. Both must hold for two minutes. Health probes and scrapes are included in the required queries. Missing 5xx series produce an empty raw query. The dashboard supplies zero only when the target is up.

## Troubleshooting

If Nginx cannot resolve backend, confirm the backend Service exists and wait for the restart. If MySQL is starting, check the PVC and Pod events. A WaitForFirstConsumer claim stays pending until MySQL is scheduled. For image errors, verify registry access or load local Linux images into Kind. After changing provisioning files, rerun the deployment script and restart the affected monitoring Deployment. Prometheus samples and Grafana runtime edits are ephemeral. The committed configuration restores the dashboard and rule.
