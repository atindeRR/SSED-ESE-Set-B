# SSED ESE Set B - Final Submission

**Campus Eats - Online Food Ordering System**  
**Name:** Yash Varshney  
**University Roll Number:** `202401100400217`  
**GitHub Fork & Branch:** https://github.com/YashVarshney005/SSED-ESE-Set-B (`submission/202401100400217`)  
**Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/130 (`#130`, `OPEN`)

---

## Verified Results

- **Docker Hub Images:**
  - `yashvarshney005/food-ordering-frontend:v1` (`73.9MB`, `sha256:14dd8d5862fd4bc426c55f61788b405b87d2322ef37cc3ab8d2b23866fcf107c`)
  - `yashvarshney005/food-ordering-backend:v1` (`373MB`, `sha256:e539fdca22f82fa8b415c271efda20565fec3bd50dc5107621ed77ef8de8b846`)
  - `yashvarshney005/food-ordering-backend:v2` (`373MB`, `sha256:3780ee8a2e3e1828ec437fe56f4f394ff07f7d50b33af1c64329bef15b52d586`, histogram buckets enabled)
- **Kubernetes Cluster (`docker-desktop`, KinD `v1.36.1`):**
  - `food-ordering` namespace: `backend` (`1/1 Running`, `0` restarts on `v2`), `frontend` (`1/1 Running`), `mysql` (`1/1 Running`), `mysql-pvc` (`Bound`, `1Gi`, `standard` StorageClass).
  - `monitoring` namespace: `prometheus` (`1/1 Running`), `grafana` (`1/1 Running`).
- **End-to-End Application & PVC Proof:** `GET /health` (`{"status":"ok"}`), `GET /api/menu` (3 items), `POST /api/orders` persisted `FOOD-1797585857114` to MySQL, and order survived `kubectl delete pod -n food-ordering -l app=mysql`.
- **Prometheus & PromQL (`food-ordering-spring` target `UP`):**
  - `v2` `/actuator/prometheus` exposes `207` `http_server_requests_seconds_bucket` series.
  - Query 1 (`sum(rate(http_server_requests_seconds_count[5m]))`): `0.5631` req/s
  - Query 2 (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`): `0.2176` s
  - Query 3 (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`): `0.0108` errors/s (after 3 real HTTP 500s during temporary MySQL scale-down)
- **Grafana Dashboard & Alerting:** Dashboard `Food Ordering Application Performance` (`4` panels) and alert `Food Ordering p95 Latency High` (`1m` evaluation, `2m` pending, `> 0.1 req/s` traffic guard, `noDataState: OK`) verified in `Normal` -> `Pending` -> `Firing` (`15:29:56`) and reverted cleanly.
- **Local Build & Manifest Checks:** `mvn -B verify` (`3/3` tests pass), `npm ci && npm run build`, `yamllint` (0 issues), `kubeconform -strict` (`21/21` valid), `kubectl apply --dry-run=client` & `--dry-run=server` (all clean).

---

## Submission Links

| Artifact | Link |
|---|---|
| GitHub Fork | https://github.com/YashVarshney005/SSED-ESE-Set-B |
| Submission Branch | https://github.com/YashVarshney005/SSED-ESE-Set-B/tree/submission/202401100400217 |
| Open Pull Request (`#130`) | https://github.com/atindeRR/SSED-ESE-Set-B/pull/130 |
| Docker Hub — Frontend | https://hub.docker.com/r/yashvarshney005/food-ordering-frontend |
| Docker Hub — Backend | https://hub.docker.com/r/yashvarshney005/food-ordering-backend |
| Repository README | [README.md](../README.md) |
| Project Source (GitHub ZIP) | https://github.com/YashVarshney005/SSED-ESE-Set-B/archive/refs/heads/submission/202401100400217.zip |
| Screenshots Folder | [docs/screenshots/](screenshots/) |
| CLI Evidence Folder | [docs/evidence/](evidence/) |

### 01. Repository Review, Fork, Remotes & Diff Summary

Forked atindeRR/SSED-ESE-Set-B to YashVarshney005/SSED-ESE-Set-B, worked on submission/202401100400217, and opened PR #130.

```text
﻿=== git remote -v ===
origin	https://github.com/YashVarshney005/SSED-ESE-Set-B.git (fetch)
origin	https://github.com/YashVarshney005/SSED-ESE-Set-B.git (push)
upstream	https://github.com/atindeRR/SSED-ESE-Set-B.git (fetch)
upstream	https://github.com/atindeRR/SSED-ESE-Set-B.git (push)
PS> git log --oneline -n 6
ebc1ca9 docs: add unified submission report, PDF, PR evidence, and full-height PromQL screenshots
414988e feat: Prometheus/Grafana monitoring, latency alert, evidence, and README
881d6e1 feat: Kubernetes deployment manifests for food-ordering stack
6ab60bd feat: multi-stage frontend Dockerfile and docker-compose setup
8f68185 feat: multi-stage backend Dockerfile, env config, and MySQL order persistence
6a84d00 init
PS> git diff --stat 6a84d00 HEAD
 .gitignore                                         |    19 +
 README.md                                          |    86 +
 backend/.dockerignore                              |     6 +
 backend/Dockerfile                                 |    24 +
 backend/pom.xml                                    |     1 +
 .../src/main/java/edu/lab/food/MenuController.java |    86 +-
 backend/src/main/resources/application.properties  |    10 +-
 .../test/java/edu/lab/food/MenuControllerTest.java |    44 +
 docker-compose.yml                                 |    46 +
 docs/SSED-ESE-Set-B-Submission.md                  |   Bin 0 -> 29230 bytes
 docs/SSED-ESE-Set-B-Submission.pdf                 |   Bin 0 -> 772997 bytes
 docs/evidence/docker-images-all.txt                |    15 +
 docs/evidence/docker-images-v1.txt                 |     3 +
 docs/evidence/docker-push-backend-v1.txt           |   Bin 0 -> 25956 bytes
 docs/evidence/docker-push-backend-v2.txt           |   Bin 0 -> 16216 bytes
 docs/evidence/q0-repo-and-pr.txt                   |    21 +
 docs/evidence/q1-00-cluster-info.txt               |    17 +
 docs/evidence/q1-01-k8s-resources.txt              |    23 +
 docs/evidence/q1-02-describe-deployments.txt       |   135 +
 docs/evidence/q1-03-api-tests.txt                  |    22 +
 docs/evidence/q1-04-pvc-persistence.txt            |    19 +
 docs/evidence/q1-05-configmap-secret-probes.txt    |    56 +
 docs/evidence/q2-01-actuator-and-targets.txt       |    23 +
 docs/evidence/q2-02-promql-results.txt             |     6 +
 docs/evidence/q2-03-alert-firing-test.txt          |     9 +
 docs/evidence/q2-04-final-k8s-state.txt            |    20 +
 docs/screenshots/q1-01-frontend-order.png          |   Bin 0 -> 66965 bytes
 docs/screenshots/q2-01-prometheus-targets.png      |   Bin 0 -> 101752 bytes
 docs/screenshots/q2-02-promql-rate.png             |   Bin 0 -> 42908 bytes
 docs/screenshots/q2-03-promql-p95.png              |   Bin 0 -> 46425 bytes
 docs/screenshots/q2-04-promql-5xx.png              |   Bin 0 -> 40428 bytes
 docs/screenshots/q2-05-grafana-dashboard.png       |   Bin 0 -> 258896 bytes
 docs/screenshots/q2-06-grafana-alert-normal.png    |   Bin 0 -> 145355 bytes
 docs/screenshots/q2-07-grafana-alert-firing.png    |   Bin 0 -> 144807 bytes
 frontend/.dockerignore                             |     7 +
 frontend/Dockerfile                                |    19 +
 frontend/nginx.conf                                |    23 +-
 frontend/package-lock.json                         | 13143 +++++++++++++++++++
 grafana/alert-rule.yaml                            |    69 +
 grafana/food-ordering-dashboard.json               |   181 +
 k8s/00-namespace.yaml                              |     6 +
 k8s/01-configmap.yaml                              |    10 +
 k8s/02-secret.yaml                                 |    10 +
 k8s/03-database-pvc.yaml                           |    11 +
 k8s/04-database.yaml                               |   101 +
 k8s/05-backend.yaml                                |    98 +
 k8s/06-frontend.yaml                               |    62 +
 k8s/07-ingress.yaml                                |    18 +
 k8s/08-monitoring-namespace.yaml                   |     6 +
 k8s/09-prometheus.yaml                             |    92 +
 k8s/10-grafana.yaml                                |   356 +
 k8s/README.md                                      |    15 +
 prometheus/prometheus.yml                          |     4 +-
 53 files changed, 14904 insertions(+), 18 deletions(-)
PS> gh pr view 130 --repo atindeRR/SSED-ESE-Set-B --json number,title,url,state,headRefName,baseRefName
{"baseRefName":"master","headRefName":"submission/202401100400217","number":130,"state":"OPEN","title":"SSED ESE Set B – Yash Varshney – 202401100400217","url":"https://github.com/atindeRR/SSED-ESE-Set-B/pull/130"}
```

### 02. Multi-Stage Dockerfiles (Frontend & Backend)

Angular builds under Node 20 and serves via Nginx 1.27; Spring Boot builds with Maven/JDK 17 and runs on slim JRE 17 as non-root uid=100.

```text
﻿=== frontend/Dockerfile ===
# Stage 1: Build Angular application with Node
FROM node:20-alpine AS builder
WORKDIR /app

ENV NG_CLI_ANALYTICS=false

COPY package*.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build -- --configuration=production

# Stage 2: Serve static bundle with Nginx
FROM nginx:1.27-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist/food-ui/browser /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
PS> Get-Content backend/Dockerfile
# Stage 1: Build with Maven and JDK 17
FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mkdir -p /root/.m2 && printf '<settings><mirrors><mirror><id>google-maven-central</id><mirrorOf>central</mirrorOf><url>https://maven-central.storage-download.googleapis.com/maven2</url></mirror></mirrors></settings>\n' > /root/.m2/settings.xml \
    && mvn -B package -Dmaven.test.skip=true

# Stage 2: Slim JRE runtime as non-root user
FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /build/target/food-api-*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

USER appuser

EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
```

### 03. Frontend Image Build (yashvarshney005/food-ordering-frontend:v1)

Multi-stage Angular production build completes and tags the Nginx runtime image.

```text
PS> docker build -t yashvarshney005/food-ordering-frontend:v1 ./frontend
... (truncated leading progress lines) ...

#12 [builder 6/6] RUN npm run build -- --configuration=production
#12 CACHED

#13 [builder 3/6] COPY package*.json ./
#13 CACHED

#14 [builder 4/6] RUN npm ci --no-audit --no-fund
#14 CACHED

#15 [builder 5/6] COPY . .
#15 CACHED

#16 [runtime 3/3] COPY --from=builder /app/dist/food-ui/browser /usr/share/nginx/html
#16 CACHED

#17 exporting to image
#17 exporting layers 0.0s done
#17 exporting manifest sha256:b9f63f08e865c0342d3b63706395f191f3e231038fdf0c173325dd750c941307
#17 exporting manifest sha256:b9f63f08e865c0342d3b63706395f191f3e231038fdf0c173325dd750c941307 done
#17 exporting config sha256:b280d87b73d48ba7ff7ce4c369a9db73a9843a0d7254c862e083a7bab0040c0c done
#17 exporting attestation manifest sha256:dd4d320af3760b7766b438de6205435311954d5937fe8c792eee0baa4c4a2bc8 0.1s done
#17 exporting manifest list sha256:dd03023f85534610181d76506f9c0be95396a8618947ff1c94389f127879c06c 0.0s done
#17 naming to docker.io/yashvarshney005/food-ordering-frontend:v1 0.0s done
#17 unpacking to docker.io/yashvarshney005/food-ordering-frontend:v1 0.0s done
#17 DONE 0.4s

View build details: docker-desktop://dashboard/build/desktop-linux/desktop-linux/lq2s9o2ufw7hghxw6lrwumvzz
```

### 04. Frontend Docker Hub Push (v1)

Docker Hub accepts yashvarshney005/food-ordering-frontend:v1 and records its registry digest.

```text
PS> docker push yashvarshney005/food-ordering-frontend:v1
... (truncated leading progress lines) ...
b464cfdf2a63: Waiting
61ca4f733c80: Waiting
01b352a5705c: Waiting
197eb75867ef: Waiting
f18232174bc9: Layer already exists
d7e507024086: Layer already exists
34a64644b756: Layer already exists
81bd8ed7ec67: Layer already exists
b464cfdf2a63: Layer already exists
61ca4f733c80: Layer already exists
01b352a5705c: Waiting
197eb75867ef: Layer already exists
488ee9777110: Layer already exists
01b352a5705c: Waiting
01b352a5705c: Waiting
01b352a5705c: Waiting
01b352a5705c: Pushed
v1: digest: sha256:dd03023f85534610181d76506f9c0be95396a8618947ff1c94389f127879c06c size: 856
```

### 05. Configuration & Manifest Validation

Verified YAML syntax (yamllint), strict Kubernetes schemas (kubeconform 21/21), and live server dry-run (kubectl apply --dry-run=server).

```text
﻿=== yamllint ===
yamllint exit: 0
PS> kubeconform -strict -summary k8s/*.yaml
Summary: 21 resources found in 11 files - Valid: 21, Invalid: 0, Errors: 0, Skipped: 0
PS> kubectl apply --dry-run=server -f k8s/
namespace/food-ordering unchanged (server dry run)
configmap/food-ordering-config unchanged (server dry run)
secret/mysql-secret configured (server dry run)
persistentvolumeclaim/mysql-pvc unchanged (server dry run)
deployment.apps/mysql unchanged (server dry run)
service/mysql unchanged (server dry run)
deployment.apps/backend unchanged (server dry run)
service/backend unchanged (server dry run)
deployment.apps/frontend unchanged (server dry run)
service/frontend unchanged (server dry run)
ingress.networking.k8s.io/food-ordering-ingress unchanged (server dry run)
namespace/monitoring unchanged (server dry run)
configmap/prometheus-config unchanged (server dry run)
deployment.apps/prometheus unchanged (server dry run)
service/prometheus unchanged (server dry run)
configmap/grafana-datasources unchanged (server dry run)
configmap/grafana-dashboard-provider unchanged (server dry run)
configmap/grafana-dashboards unchanged (server dry run)
configmap/grafana-alerting unchanged (server dry run)
deployment.apps/grafana unchanged (server dry run)
service/grafana unchanged (server dry run)
```

### 06. Backend Image Build (yashvarshney005/food-ordering-backend:v2)

Multi-stage Maven build completes and packages the Spring Boot JAR with Prometheus histogram support.

```text
PS> docker build -t yashvarshney005/food-ordering-backend:v2 ./backend
... (truncated leading progress lines) ...
#14 CACHED

#15 [builder 6/6] RUN mkdir -p /root/.m2 && printf '<settings><mirrors><mirror><id>google-maven-central</id><mirrorOf>c
entral</mirrorOf><url>https://maven-central.storage-download.googleapis.com/maven2</url></mirror></mirrors></settings>\
n' > /root/.m2/settings.xml     && mvn -B package -Dmaven.test.skip=true
#15 CACHED

#16 [runtime 2/5] WORKDIR /app
#16 CACHED

#17 [builder 2/6] WORKDIR /build
#17 CACHED

#18 [runtime 5/5] RUN chown appuser:appgroup /app/app.jar
#18 CACHED

#19 exporting to image
#19 exporting layers 0.0s done
#19 exporting manifest sha256:50cb4df4d0fce8b47b3fca4692043c323529e4fa9974d9666e46edc97b19c0fb 0.0s done
#19 exporting config sha256:065d56bf08741b59d0f8462c617f8c70773539d9ffd634396bb236f61fd53748 done
#19 exporting attestation manifest sha256:60fc155125a1013b08f83b0c9571fc258e17054255762196227e98f89c8f50b7 0.1s done
#19 exporting manifest list sha256:492e231af370fe25ad74783c9698046fab874c5627cfc2eaa8104c65d6342f26
#19 exporting manifest list sha256:492e231af370fe25ad74783c9698046fab874c5627cfc2eaa8104c65d6342f26 0.0s done
#19 naming to docker.io/yashvarshney005/food-ordering-backend:v2 done
#19 unpacking to docker.io/yashvarshney005/food-ordering-backend:v2 0.0s done
#19 DONE 0.4s

View build details: docker-desktop://dashboard/build/desktop-linux/desktop-linux/zd01oisot06zny2i1lipthjfq
```

### 07. Backend Docker Hub Push (v1 & v2) & Digests

Both backend:v1 and backend:v2 pushed to Docker Hub; local image table confirms all tags and digests.

```text
PS> docker images --digests
﻿REPOSITORY                                  TAG       DIGEST                                                                    IMAGE ID       CREATED          SIZE
yashvarshney005/food-ordering-backend       v2        sha256:3780ee8a2e3e1828ec437fe56f4f394ff07f7d50b33af1c64329bef15b52d586   3780ee8a2e3e   30 seconds ago   373MB
yashvarshney005/food-ordering-backend       v1        sha256:e539fdca22f82fa8b415c271efda20565fec3bd50dc5107621ed77ef8de8b846   e539fdca22f8   40 minutes ago   373MB
yashvarshney005/food-ordering-frontend      v1        sha256:14dd8d5862fd4bc426c55f61788b405b87d2322ef37cc3ab8d2b23866fcf107c   14dd8d5862fd   53 minutes ago   73.9MB
docker/desktop-containerd-registry-mirror   v0.0.4    sha256:8eff7fdd19395c4b32f66fe7b18a5ef05c1fd11b999323cd192ca1765f705184   8eff7fdd1939   6 months ago     51.1MB
docker/desktop-cloud-provider-kind          v0.6.0    sha256:46d51b990e97493119aac0907bcf50fd69660dc8637765a517642f1677acdb76   46d51b990e97   6 months ago     613MB
envoyproxy/envoy                            v1.36.7   sha256:29d778ba078e0404d18fa45ffb834c062071b0f81dc0a6a41501ce8e23a0059f   29d778ba078e   6 months ago     253MB
kindest/node                                v1.36.1   sha256:3489c7674813ba5d8b1a9977baea8a6e553784dab7b84759d1014dbd78f7ebd5   3489c7674813   6 months ago     1.31GB
mysql                                       8.0       sha256:7dcddc01f13bab2f15cde676d44d01f61fc9f99fe7785e86196dfc07d358ae2b   7dcddc01f13b   7 months ago     1.1GB
quay.io/prometheus/prometheus               <none>    sha256:b1935d181b6dd8e9c827705e89438815337e1b10ae35605126f05f44e5c6940f   b1935d181b6d   2 years ago      114MB
quay.io/prometheus/prometheus               v2.55.1   sha256:2659f4c2ebb718e7695cb9b25ffa7d6be64db013daba13e05c875451cf51b0d3   2659f4c2ebb7   2 years ago      223MB
mirror.gcr.io/grafana/grafana               <none>    sha256:83c713850a2cf743813febc1bb8fb14e57ae2e76913ba5dea5d423f7c321a2c5   83c713850a2c   2 years ago      133MB
grafana/grafana-oss                         11.3.0    <none>                                                                    a0f881232a6f   2 years ago      258MB
grafana/grafana                             11.3.0    <none>                                                                    a0f881232a6f   2 years ago      258MB
mirror.gcr.io/grafana/grafana               11.3.0    sha256:a0f881232a6fb71a0554a47d0fe2203b6888fe77f4cefb7ea62bed7eb54e13c3   a0f881232a6f   2 years ago      258MB
```

### 08. Kubernetes Cluster, Namespaces & StorageClass

Verified Docker Desktop KinD cluster v1.36.1, food-ordering and monitoring namespaces, and default standard StorageClass.

```text
﻿=== kubectl config current-context ===
docker-desktop
PS> kubectl get nodes -o wide
NAME                    STATUS   ROLES           AGE   VERSION   INTERNAL-IP   EXTERNAL-IP   OS-IMAGE                       KERNEL-VERSION                             CONTAINER-RUNTIME
desktop-control-plane   Ready    control-plane   63m   v1.36.1   172.19.0.2    <none>        Debian GNU/Linux 13 (trixie)   6.6.87.2-microsoft-standard-WSL2 (amd64)   containerd://2.3.1
PS> kubectl get ns food-ordering monitoring
NAME            STATUS   AGE
food-ordering   Active   62m
monitoring      Active   50m
PS> kubectl get storageclass
NAME                 PROVISIONER             RECLAIMPOLICY   VOLUMEBINDINGMODE      ALLOWVOLUMEEXPANSION   AGE
hostpath             rancher.io/local-path   Delete          WaitForFirstConsumer   false                  63m
standard (default)   rancher.io/local-path   Delete          WaitForFirstConsumer   false                  63m
PS> kubectl get ingressclass
kubectl : No resources found
At line:55 char:9
+ $c0 += (kubectl get ingressclass 2>&1)
+         ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
    + CategoryInfo          : NotSpecified: (No resources found:String) [], RemoteException
    + FullyQualifiedErrorId : NativeCommandError
```

### 09. Kubernetes Workload Verification (Pods, Services & Bound PVC)

All application pods Running and Ready; ClusterIP/NodePort Services created; 1Gi MySQL PVC Bound.

```text
﻿=== kubectl get all,pvc,cm,secret,ingress -n food-ordering ===
NAME                           READY   STATUS    RESTARTS       AGE     IP           NODE                    NOMINATED NODE   READINESS GATES
pod/backend-7b778c6f7f-f56k4   1/1     Running   2 (115s ago)   4m36s   10.244.0.6   desktop-control-plane   <none>           <none>
pod/frontend-f447b6fbc-mznts   1/1     Running   0              4m36s   10.244.0.7   desktop-control-plane   <none>           <none>
pod/mysql-fc5459686-k5mzx      1/1     Running   0              4m36s   10.244.0.8   desktop-control-plane   <none>           <none>

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE     SELECTOR
service/backend    ClusterIP   10.96.45.234    <none>        8080/TCP       4m36s   app=backend
service/frontend   NodePort    10.96.24.142    <none>        80:30080/TCP   4m36s   app=frontend
service/mysql      ClusterIP   10.96.119.232   <none>        3306/TCP       4m36s   app=mysql

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE     VOLUMEMODE
persistentvolumeclaim/mysql-pvc   Bound    pvc-4a675556-1306-4b11-a53e-72a38b97bf11   1Gi        RWO            standard       <unset>                 4m36s   Filesystem

NAME                             DATA   AGE
configmap/food-ordering-config   4      4m36s
configmap/kube-root-ca.crt       1      4m38s

NAME                  TYPE     DATA   AGE
secret/mysql-secret   Opaque   3      4m36s

NAME                                              CLASS    HOSTS   ADDRESS   PORTS   AGE
ingress.networking.k8s.io/food-ordering-ingress   <none>   *                 80      4m36s
```

### 10. ConfigMap, Secret, Probes & Resource Limits

Verified non-sensitive ConfigMap DNS settings, Secret keys (without exposing passwords), /health probes, and CPU/memory limits.

```text
﻿=== kubectl get configmap,secret -n food-ordering ===
NAME                             DATA   AGE
configmap/food-ordering-config   4      44m
configmap/kube-root-ca.crt       1      44m

NAME                  TYPE     DATA   AGE
secret/mysql-secret   Opaque   3      44m
PS> kubectl describe configmap food-ordering-config -n food-ordering
Name:         food-ordering-config
Namespace:    food-ordering
Labels:       <none>
Annotations:  <none>

Data
====
APP_PORT:
----
8080

MYSQL_DATABASE:
----
food

MYSQL_HOST:
----
mysql.food-ordering.svc.cluster.local

MYSQL_PORT:
----
3306


BinaryData
====

Events:  <none>
PS> kubectl describe secret mysql-secret -n food-ordering
Name:         mysql-secret
Namespace:    food-ordering
Labels:       <none>
Annotations:  <none>

Type:  Opaque

Data
====
MYSQL_PASSWORD:       9 bytes
MYSQL_ROOT_PASSWORD:  14 bytes
MYSQL_USER:           4 bytes
PS> kubectl get pod -n food-ordering -l app=backend -o jsonpath='{.items[0].spec.containers[0].resources}'
PS> kubectl get pod -n food-ordering -l app=backend -o jsonpath='{.items[0].spec.containers[0].livenessProbe}'
PS> kubectl get pod -n food-ordering -l app=backend -o jsonpath='{.items[0].spec.containers[0].readinessProbe}'
{"limits":{"cpu":"500m","memory":"512Mi"},"requests":{"cpu":"100m","memory":"256Mi"}}

{"failureThreshold":4,"httpGet":{"path":"/health","port":8080,"scheme":"HTTP"},"initialDelaySeconds":60,"periodSeconds":10,"successThreshold":1,"timeoutSeconds":3}

{"failureThreshold":6,"httpGet":{"path":"/health","port":8080,"scheme":"HTTP"},"initialDelaySeconds":15,"periodSeconds":5,"successThreshold":1,"timeoutSeconds":3}
```

### 11. Q1 Functional API Verification & v1 Metrics Check

Confirmed /health, /api/menu, POST /api/orders, MySQL order retrieval, and confirmed v1 lacked _bucket series.

```text
﻿=== GET http://localhost:8085/health ===
{"status":"ok"}
PS> (Invoke-WebRequest -UseBasicParsing http://localhost:8085/api/menu).Content
[{"name":"Margherita Pizza","price":249,"id":1},{"name":"Veg Burger","price":129,"id":2},{"name":"Pasta Alfredo","price":199,"id":3}]
PS> Invoke-RestMethod -Method Post -ContentType 'application/json' -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://localhost:8085/api/orders
{"orderId":"FOOD-1797585857114","items":[{"id":1,"name":"Margherita Pizza","price":249}],"message":"Demo order received"}
PS> (Invoke-WebRequest -UseBasicParsing http://localhost:8085/api/orders).Content
[{"orderId":"FOOD-1797585857114","itemsJson":"[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]","createdAt":"2026-12-18T09:24:21.000+00:00"}]
PS> (Invoke-WebRequest -UseBasicParsing http://localhost:8085/actuator/prometheus).Content | Select-String "http_server_requests_seconds"
# HELP http_server_requests_seconds  
# TYPE http_server_requests_seconds summary
http_server_requests_seconds_count{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/api/menu"} 1
http_server_requests_seconds_sum{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/api/menu"} 0.041449413
http_server_requests_seconds_count{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/api/orders"} 1
http_server_requests_seconds_sum{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/api/orders"} 0.613226995
http_server_requests_seconds_count{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/health"} 23
http_server_requests_seconds_sum{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/health"} 1.575009696
http_server_requests_seconds_count{error="none",exception="none",method="POST",outcome="SUCCESS",status="200",uri="/api/orders"} 1
http_server_requests_seconds_sum{error="none",exception="none",method="POST",outcome="SUCCESS",status="200",uri="/api/orders"} 4.802210955
# HELP http_server_requests_seconds_max  
# TYPE http_server_requests_seconds_max gauge
v1 _bucket count: 0
```

### 12. Application Menu (Normal Frontend UI)

Initial Campus Eats Angular frontend at http://localhost:8085/ displaying all three menu items retrieved from the backend.

![12. Application Menu (Normal Frontend UI)](screenshots/q1-00-frontend-menu.png)

### 13. Successful Demo Order Placement (Frontend UI)

Clicking 'Place demo order' submits POST /api/orders and displays the assigned order confirmation banner.

![13. Successful Demo Order Placement (Frontend UI)](screenshots/q1-01-frontend-order.png)

### 14. MySQL PVC Persistence Proof Across Pod Deletion

Verified order FOOD-1797585857114 inside MySQL before and after deleting the mysql pod and rolling out replacement pod.

```text
﻿=== 1. PVC status ===
NAME        STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE
mysql-pvc   Bound    pvc-4a675556-1306-4b11-a53e-72a38b97bf11   1Gi        RWO            standard       <unset>                 6m3s
PS> kubectl get pods -n food-ordering -l app=mysql
PS> "SELECT order_id, items_json, created_at FROM orders;" | kubectl exec -i -n food-ordering deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE"'
NAME                    READY   STATUS    RESTARTS   AGE
mysql-fc5459686-8s2fm   1/1     Running   0          64s
order_id	items_json	created_at
FOOD-1797585857114	[{"id":1,"name":"Margherita Pizza","price":249}]	2026-12-18 09:24:21
PS> kubectl delete pod -n food-ordering -l app=mysql
PS> kubectl rollout status deployment/mysql -n food-ordering --timeout=180s
pod "mysql-fc5459686-8s2fm" deleted from food-ordering namespace
Waiting for deployment "mysql" rollout to finish: 0 of 1 updated replicas are available...
deployment "mysql" successfully rolled out
PS> kubectl get pods -n food-ordering -l app=mysql
PS> "SELECT order_id, items_json, created_at FROM orders;" | kubectl exec -i -n food-ordering deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE"'
NAME                    READY   STATUS    RESTARTS   AGE
mysql-fc5459686-xn5dr   1/1     Running   0          22s
order_id	items_json	created_at
FOOD-1797585857114	[{"id":1,"name":"Margherita Pizza","price":249}]	2026-12-18 09:24:21
PS> (Invoke-WebRequest -UseBasicParsing http://localhost:8085/api/orders).Content
[{"orderId":"FOOD-1797585857114","itemsJson":"[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]","createdAt":"2026-12-18T09:24:21.000+00:00"}]
```

### 15. Backend v2 Histogram Buckets & Prometheus UP Target

Enabled percentiles-histogram in v2 (207 _bucket series) and verified Prometheus target food-ordering-spring is UP.

```text
﻿=== backend:v2 /actuator/prometheus _bucket count: 207 ===
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001048576"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001398101"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001747626"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.002097151"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.002446676"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.002796201"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.003145726"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.003495251"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.003844776"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.004194304"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.005592405"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.006990506"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.008388607"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.009786708"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.011184809"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.01258291"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.013981011"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.015379112"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.016777216"} 0
PS> (Invoke-WebRequest -UseBasicParsing http://localhost:9090/api/v1/targets).Content
{"status":"success","data":{"activeTargets":[{"discoveredLabels":{"__address__":"backend.food-ordering.svc.cluster.local:8080","__metrics_path__":"/actuator/prometheus","__scheme__":"http","__scrape_interval__":"15s","__scrape_timeout__":"10s","job":"food-ordering-spring"},"labels":{"instance":"backend.food-ordering.svc.cluster.local:8080","job":"food-ordering-spring"},"scrapePool":"food-ordering-spring","scrapeUrl":"http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus","globalUrl":"http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus","lastError":"","lastScrape":"2026-12-18T09:47:16.651263374Z","lastScrapeDuration":0.199517992,"health":"up","scrapeInterval":"15s","scrapeTimeout":"10s"}],"droppedTargets":[],"droppedTargetCounts":{"food-ordering-spring":0}}}
```

### 16. Prometheus Targets UI Screenshot

Verified food-ordering-spring endpoint http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus is UP.

![16. Prometheus Targets UI Screenshot](screenshots/q2-01-prometheus-targets.png)

### 17. Traffic Generation & PromQL API Verification

Generated live menu/order traffic plus 3 genuine HTTP 500s and queried all three PromQL expressions via Prometheus API.

```text
﻿=== Query 1: sum(rate(http_server_requests_seconds_count[5m])) ===
{"status":"success","data":{"resultType":"vector","result":[{"metric":{},"value":[1797587428.632,"0.5630985571864354"]}]}}
PS> Invoke-RestMethod "http://localhost:9090/api/v1/query?query=histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))"
{"status":"success","data":{"resultType":"vector","result":[{"metric":{},"value":[1797587428.676,"0.2175909620624754"]}]}}
PS> Invoke-RestMethod 'http://localhost:9090/api/v1/query?query=sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'
{"status":"success","data":{"resultType":"vector","result":[{"metric":{},"value":[1797587428.717,"0.010789451759811133"]}]}}
```

### 18. PromQL Query 1 - HTTP Request Rate

sum(rate(http_server_requests_seconds_count[5m])) measures total requests/sec across all endpoints (0.5631 req/s).

![18. PromQL Query 1 - HTTP Request Rate](screenshots/q2-02-promql-rate.png)

### 19. PromQL Query 2 - 95th Percentile Latency

histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) tracks p95 response latency (0.2176 s).

![19. PromQL Query 2 - 95th Percentile Latency](screenshots/q2-03-promql-p95.png)

### 20. PromQL Query 3 - HTTP 5xx Server Error Rate

sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) tracks 5xx errors/sec (0.0108 errors/s during DB outage test).

![20. PromQL Query 3 - HTTP 5xx Server Error Rate](screenshots/q2-04-promql-5xx.png)

### 21. Grafana Dashboard - Food Ordering Application Performance

Provisioned 4-panel dashboard displaying request rate, p95 latency, 5xx rate, and scrape target UP status.

![21. Grafana Dashboard - Food Ordering Application Performance](screenshots/q2-05-grafana-dashboard.png)

### 22. Grafana Alert Rule - Normal State (Production Threshold > 1s)

Rule 'Food Ordering p95 Latency High' with 1m interval, 2m pending, > 0.1 req/s traffic guard, and noDataState: OK.

![22. Grafana Alert Rule - Normal State (Production Threshold > 1s)](screenshots/q2-06-grafana-alert-normal.png)

### 23. Grafana Alert Rule - Controlled Firing Test Output & Screenshot

Temporarily lowered live threshold to 0.001s; observed pending -> firing transition after 2m, then reverted to 1s.

```text
﻿=== Controlled Alert Firing Test (temporary threshold > 0.001s with rate > 0.1 req/s, for: 2m) ===
[15:28:14] rule=Food Ordering p95 Latency High state=pending health=ok
[15:28:34] rule=Food Ordering p95 Latency High state=pending health=ok
[15:28:55] rule=Food Ordering p95 Latency High state=pending health=ok
[15:29:15] rule=Food Ordering p95 Latency High state=pending health=ok
[15:29:36] rule=Food Ordering p95 Latency High state=pending health=ok
[15:29:56] rule=Food Ordering p95 Latency High state=firing health=ok
PS> (Invoke-RestMethod http://localhost:3000/api/prometheus/grafana/api/v1/rules).data.groups[0].rules[0]
{"status":"success","data":{"groups":[{"name":"food-ordering-alerts","file":"Food Ordering","rules":[{"state":"firing","name":"Food Ordering p95 Latency High","query":"histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) | sum(rate(http_server_requests_seconds_count[5m]))","duration":120,"annotations":{"summary":"Food Ordering backend p95 latency exceeded 1s for 2m while request rate \u003e 0.1 req/s"},"activeAt":"2026-12-18T09:59:50Z","alerts":[{"labels":{"alertname":"Food Ordering p95 Latency High","grafana_folder":"Food Ordering","service":"food-ordering-backend","severity":"warning"},"annotations":{"summary":"Food Ordering backend p95 latency exceeded 1s for 2m while request rate \u003e 0.1 req/s"},"state":"Alerting","activeAt":"2026-12-18T09:59:50Z","value":"1e+00"}],"totals":{"alerting":1},"totalsFiltered":{"alerting":1},"labels":{"service":"food-ordering-backend","severity":"warning"},"health":"ok","type":"alerting","lastEvaluation":"2026-12-18T09:59:50Z","evaluationTime":0.020793699}],"totals":{"firing":1},"interval":60,"lastEvaluation":"2026-12-18T09:59:50Z","evaluationTime":0.020793699}],"totals":{"firing":1}}}
```

![23. Grafana Alert Rule - Controlled Firing Test Output & Screenshot](screenshots/q2-07-grafana-alert-firing.png)

### 24. Final Kubernetes Cluster State (food-ordering & monitoring)

Confirmed all pods Running/Ready in both food-ordering and monitoring namespaces after reverting test alert threshold.

```text
PS> kubectl get pods,svc,pvc -n food-ordering -o wide
﻿NAME                           READY   STATUS    RESTARTS   AGE   IP            NODE                    NOMINATED NODE   READINESS GATES
pod/backend-7b4c89b6fd-grbvk   1/1     Running   0          17m   10.244.0.16   desktop-control-plane   <none>           <none>
pod/frontend-f447b6fbc-mznts   1/1     Running   0          42m   10.244.0.7    desktop-control-plane   <none>           <none>
pod/mysql-fc5459686-r2wr5      1/1     Running   0          13m   10.244.0.17   desktop-control-plane   <none>           <none>

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE   SELECTOR
service/backend    ClusterIP   10.96.45.234    <none>        8080/TCP       42m   app=backend
service/frontend   NodePort    10.96.24.142    <none>        80:30080/TCP   42m   app=frontend
service/mysql      ClusterIP   10.96.119.232   <none>        3306/TCP       42m   app=mysql

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE   VOLUMEMODE
persistentvolumeclaim/mysql-pvc   Bound    pvc-4a675556-1306-4b11-a53e-72a38b97bf11   1Gi        RWO            standard       <unset>                 42m   Filesystem
PS> kubectl get pods,svc -n monitoring -o wide
NAME                             READY   STATUS        RESTARTS   AGE     IP            NODE                    NOMINATED NODE   READINESS GATES
pod/grafana-6846799dcb-54jdk     1/1     Running       0          37s     10.244.0.19   desktop-control-plane   <none>           <none>
pod/grafana-fdd8d4c4c-cwkwf      1/1     Terminating   0          5m15s   10.244.0.18   desktop-control-plane   <none>           <none>
pod/prometheus-f9589cbdf-6t7t9   1/1     Running       0          25m     10.244.0.13   desktop-control-plane   <none>           <none>

NAME                 TYPE       CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE   SELECTOR
service/grafana      NodePort   10.96.137.241   <none>        3000:30300/TCP   30m   app=grafana
service/prometheus   NodePort   10.96.68.235    <none>        9090:30090/TCP   30m   app=prometheus
```

### 25. Open GitHub Pull Request (#130)

Public GitHub pull request from YashVarshney005:submission/202401100400217 to atindeRR:master is OPEN.

![25. Open GitHub Pull Request (#130)](screenshots/q3-01-open-pr-130.png)


---

### Honest Limitations
1. **No `kube-state-metrics`:** Lightweight standalone Prometheus + Grafana manifests (`monitoring` namespace) were used instead of `kube-prometheus-stack` to fit the 16 GB RAM budget; Panel 4 monitors `up{job="food-ordering-spring"}` (scrape reachability) rather than pod readiness metrics.
2. **No Ingress Controller:** Docker Desktop KinD has no default `IngressClass`, so `frontend` uses `NodePort` (`30080`) + `kubectl port-forward` (`http://localhost:8085`) while `k8s/07-ingress.yaml` remains valid.
3. **External Registry / Mirror Adjustments:** `k8s/09-prometheus.yaml` uses `quay.io/prometheus/prometheus:v2.55.1`, `k8s/10-grafana.yaml` uses `mirror.gcr.io/grafana/grafana:11.3.0`, and `backend/Dockerfile` uses `maven-central.storage-download.googleapis.com/maven2` to bypass Docker Hub / Maven Central `429` rate limits encountered during build/deployment.
4. **Manual Screenshot Items:** Raw terminal outputs are saved in `docs/evidence/*.txt` (no synthetic terminal images were rendered), and Docker Hub web UI pages (`hub.docker.com`) were blocked by an external-URL browser prompt timeout.
