# README requirement-by-requirement audit

Authority: the complete original examination text at the start of README.md.
Student: Nirmal Singh, university roll number 202401100400130.
Status: application and monitoring execution verified. Runtime evidence is recorded
in evidence/. Git push and examiner PR are verified. Moodle submission remains with the student.

## General instructions and scenario

| ID | Requirement | Implementation / deliverable | Verification / status |
|---|---|---|---|
| G1 | Attempt Q1 and Q2 on the same supplied food ordering application | frontend/, backend/, k8s/, prometheus/, grafana/ | Verified: same supplied source and deployment used for both questions |
| G2 | Minikube, Kind, or available Kubernetes cluster | k8s/kind.yaml | Verified: evidence/cluster.txt; Kind node Ready |
| G3 | Build and push application images to accessible registry | Dockerfiles; scripts/Publish-Images.ps1 | Verified: both build logs, registry-push.txt and remote manifest inspections |
| G4 | Standard Kubernetes YAML, no provider specific services | k8s/ | Verified: Kustomize render, server apply and Running resources |
| G5 | Ingress where available, otherwise NodePort/port-forward | k8s/06-frontend.yaml, optional 07-ingress.yaml | Verified: no IngressClass; NodePort http://localhost:30080 |
| G6 | Supplied Angular, Java Spring Boot and MySQL baseline | Original application retained | Verified: original Angular/Spring Boot/MySQL baseline retained |
| G7 | Source/configuration modifications permitted | Focused deployment/metrics changes | Verified: focused source/configuration changes reviewed |
| G8a | Submit source code | frontend/src/, backend/src/ | Complete in repository; Moodle upload pending |
| G8b | Submit Dockerfiles and Kubernetes manifests | frontend/Dockerfile, backend/Dockerfile, k8s/ | Verified: build logs and kubernetes-final.txt |
| G8c | Submit Prometheus configuration | prometheus/prometheus.yml | Verified: promtool.txt and targets.json |
| G8d | Submit Grafana dashboard export | grafana/dashboards/food-ordering-dashboard.json | Verified: real Grafana API export; dashboard imports and renders |
| G8e | Submit screenshots | evidence/ | Verified: genuine screenshots under evidence/ |
| G8f | README commands and URLs | README.md implementation appendix | Complete: README reproduction commands, URLs and verification |
| G9 | Fork before cloning (worded Set A in original Set B paper) | origin points to supplied itsapexdanav Set B fork | User-confirmed fork; origin verified; historical fork-before-clone sequence unprovable; Set A wording recorded |
| G10 | Clone own fork, not instructor repository | Existing local checkout, origin fork URL | Verified: origin is supplied student fork |
| G11 | Work in own fork | Current checkout | Verified: work committed and pushed to student fork branch ese/nirmal-singh-food-ordering |
| G12 | Meaningful regular commits and push to fork | Git history | Verified: meaningful commits pushed; remote branch and examiner PR verified |
| G13 | Mandatory PR to instructor | atindeRR/SSED-ESE-Set-B | Verified: open PR https://github.com/atindeRR/SSED-ESE-Set-B/pull/15 targets atindeRR master from student fork |
| G14a | PR name and university roll number | docs/PR-BODY.md | Verified: PR description includes Nirmal Singh and 202401100400130 |
| G14b | PR deployment details, application URL, completed task summary | docs/PR-BODY.md | Verified: PR description includes actual Kind deployment, localhost URL and completed work summary |
| G15a | Moodle fork URL | docs/SUBMISSION.md | Fork URL documented; student Moodle submission pending |
| G15b | Moodle PR URL | docs/SUBMISSION.md | Verified PR URL documented; student Moodle upload pending |
| G15c | Moodle completed source/configuration | Repository | Source/configuration complete locally; Moodle upload pending |
| G15d | Moodle screenshots and deployment/monitoring evidence | evidence/ | Real evidence captured; Moodle upload pending |
| G15e | Moodle README setup, URLs and verification | README.md | README complete; Moodle upload pending |
| S1 | Customers browse sample menu and place demo orders | frontend/src/main.ts, backend MenuController.java | Verified: frontend-menu.png and frontend-order.png |
| S2 | Endpoints /api/menu, /api/orders, /health, /actuator/prometheus | Backend controllers and Actuator | Verified: application.json and metrics.txt |

## Q1 Part A: Docker containerization (10 marks)

| ID | Requirement | Implementation | Verification / status |
|---|---|---|---|
| A1 | Review supplied Angular and Spring Boot code | frontend/, backend/ | Complete: Angular 18, Java 17/Maven, port 8080 source review |
| A2 | Frontend and backend Dockerfiles | frontend/Dockerfile, backend/Dockerfile | Verified: both Docker build logs and image IDs |
| A3 | Multi-stage build/runtime separation | Both Dockerfiles | Verified: build/runtime stages built successfully |
| A4 | Build and tag both images | Local :exam tags; registry tags after username supplied | Verified: :exam images and evidence/images.txt |
| A5 | Push both images | scripts/Publish-Images.ps1 | Verified: registry-push.txt and both remote registry manifest inspections |
| A6 | Environment variables for MySQL connection | application.properties, ConfigMap, Secret references | Verified: environment references, Actuator DB health UP and SQL connection |

## Q1 Part B: Kubernetes deployment (30 marks) and verification

| ID | Requirement | Implementation | Verification / status |
|---|---|---|---|
| B0 | Create AND apply manifests | k8s/kustomization.yaml | Verified: manifests applied to running food-exam cluster |
| B1 | Namespace food-ordering | 00-namespace.yaml | Verified: food-ordering Namespace and live resources |
| B2a | Frontend Deployment | 06-frontend.yaml | Verified: frontend Running/Ready in kubernetes-final.txt |
| B2b | Backend Deployment | 05-backend.yaml | Verified: backend Running/Ready in kubernetes-final.txt |
| B2c | MySQL Deployment | 04-database.yaml | Verified: MySQL Ready plus SQL persistence evidence |
| B3a | Backend ClusterIP Service | 05-backend.yaml | Verified: backend ClusterIP in kubernetes-final.txt |
| B3b | MySQL ClusterIP Service | 04-database.yaml | Verified: MySQL ClusterIP in kubernetes-final.txt |
| B4 | Expose frontend via Ingress or NodePort | 06-frontend.yaml; optional 07-ingress.yaml | Verified: NodePort 30080; frontend screenshots |
| B5 | ConfigMap database host, name, application port | 01-configmap.yaml | Verified: food-config and running deployment configuration |
| B6 | Secret MySQL credentials | 02-secret.yaml template; scripts/New-Secrets.ps1 generates private values | Verified: generated Secret referenced by MySQL/backend; no committed credential values |
| B7 | MySQL PVC and persistent storage | 03-database-pvc.yaml; database volume mount | Verified: PVC Bound; retained row after different MySQL Pod UID in mysql-persistence.txt |
| B8 | Frontend/backend CPU/memory requests and limits | 05-backend.yaml, 06-frontend.yaml | Verified: pods-description.txt CPU/memory requests and limits |
| B9 | Backend liveness AND readiness /health | 05-backend.yaml | Verified: pods-description.txt /health liveness/readiness and application.json |
| B10 | Backend MySQL Kubernetes Service DNS | ConfigMap JDBC mysql.food-ordering.svc.cluster.local | Verified: Service DNS JDBC configuration; DB health UP and SQL |
| B11a | Frontend retrieves menu through backend | Nginx /api/ proxy, Angular HttpClient | Verified: application.json and frontend-menu.png via frontend proxy |
| B11b | Frontend submits successful demo order | Angular order button and /api/orders | Verified: successful POST and Angular order screenshot |
| V1 | kubectl get pods shows Running/Ready | evidence/ | Verified: kubernetes-final.txt all six Pods Running/Ready |
| V2 | kubectl get svc shows expected Services | evidence/ | Verified: kubernetes-final.txt expected Services |
| V3 | PVC Bound where dynamic provisioning available | Default StorageClass, no hardcoded provider | Verified: PVC Bound, default standard StorageClass, persistence test |
| V4 | Frontend accessible via URL/port-forward | NodePort; documented fallback | Verified: localhost:30080 and frontend screenshots |
| V5 | Menu load and successful order response | evidence/ | Verified: menu and order HTTP assertions and browser capture |

## Q1 deliverables, outcome and marking audit (50 marks)

| Criterion | Marks | Files / evidence required | Status |
|---|---:|---|---|
| Frontend/backend Dockerfiles and builds | 6 | Both Dockerfiles; genuine build output | Verified: both real image builds and image inspections |
| Image tagging and registry push | 4 | Image names, registry links, push digests | Verified: public registry manifests and push digests |
| Namespace, Deployments, Services | 10 | k8s/ and live resource output | Verified: live Kubernetes evidence |
| ConfigMap and Secret | 4 | ConfigMap, credential-free template/generator, live keys | Verified: actual configuration and Secret key references |
| MySQL PVC and persistence | 4 | PVC, mount and persistence evidence | Verified: Bound PVC and retained SQL row after Pod replacement |
| Ingress/NodePort and connectivity | 4 | Frontend Service and menu/order success | Verified: NodePort and real browser/API tests |
| Resource requests/limits and probes | 4 | Frontend/backend Deployment Pod descriptions | Verified: Pod descriptions and healthy endpoints |
| Demonstration/deployment evidence | 4 | Screenshots or command output, application URL, menu/order tests | Verified: command output, URLs and genuine screenshots |
| Documentation and submission quality | 4 | README setup/URLs, requirement audit, valid PR, Moodle package | Verified: complete documentation and mandatory PR; student Moodle upload pending |
| Expected outcome | - | All three applications deployed, connectivity/configuration/probes/storage working | Verified: working Kubernetes app, connectivity, health and persistent MySQL |

## Q2 Part A: metrics and Prometheus (20 marks)

| ID | Requirement | Implementation | Verification / status |
|---|---|---|---|
| M1 | Metrics at /actuator/prometheus | application.properties, Actuator | Verified: evidence/metrics.txt from live endpoint |
| M2 | Actuator + Micrometer Prometheus enabled | backend/pom.xml | Verified: live Micrometer metric names, counters and buckets |
| M3 | Prometheus scrapes backend Service in food-ordering | prometheus/prometheus.yml and k8s/monitoring/ | Verified: promtool.txt and targets.json in-cluster backend DNS |
| M4 | Backend scrape target UP | Same deployment as Q1 | Verified: target UP in targets.json and prometheus-targets.png |
| M5a | Execute/explain exact HTTP request rate query | docs/PROMQL.md; dashboard panel 1 | Verified: queries.json and promql-1.png; explained in docs/PROMQL.md |
| M5b | Execute/explain p95 latency histogram query | Histogram enabled; docs/PROMQL.md; panel 2 | Verified: actual buckets and finite p95; queries.json and promql-2.png |
| M5c | Execute/explain 5xx response rate query | docs/PROMQL.md; panel 3 | Verified: controlled 500 data, queries.json and promql-3.png |
| M5d | Adapt names only if instrumentation differs | Keep supplied Micrometer query names | Verified: deployed names match original three supplied queries |

## Q2 Part B: Grafana dashboard (15 marks)

| ID | Requirement | Implementation | Verification / status |
|---|---|---|---|
| D1 | Connect Grafana to Prometheus | grafana/provisioning/datasources/prometheus.yaml | Verified: grafana-datasource.json status OK |
| D2 | Name Food Ordering Application Performance | grafana/dashboards/food-ordering-dashboard.json | Verified: exact title, actual API export and browser screenshot |
| D3 | HTTP request rate over time panel | Panel 1 | Verified: correct req/s time series with collected data |
| D4 | 95th percentile HTTP latency panel | Panel 2 | Verified: correct p95 seconds time series with collected data |
| D5 | HTTP 5xx response rate panel | Panel 3 | Verified: 5xx req/s time series with controlled error data |
| D6 | Backend Pod readiness if kube-state-metrics available | kube-state-metrics + panel 4 | Verified: kube-state-metrics available; panel shows one Ready backend Pod |
| D7 | Meaningful titles, correct queries, suitable visuals | Dashboard JSON | Verified: all four panels in grafana-dashboard.png |

## Q2 Part C: Grafana alerting (10 marks)

| ID | Requirement | Implementation | Verification / status |
|---|---|---|---|
| L1 | One Grafana alert rule | grafana/provisioning/alerting/latency.yaml | Verified: one rule in grafana-alert-rules.json |
| L2 | p95 latency exceeds 1 second | PromQL threshold with traffic guard | Verified: query threshold and actual Firing demonstration |
| L3 | Persists for 2 consecutive minutes | for: 2m | Verified: 120-second duration in rule/status JSON and actual Firing |
| L4 | Minimum traffic or no-request false alert prevention | rate > 0.1 req/s; noDataState OK | Verified: >0.1 req/s traffic guard and noDataState OK |
| L5 | Meaningful name and evaluation interval | High HTTP Response Latency; 30s | Verified: exact rule title and 30-second interval in alert screenshot/API |
| L6 | Controlled or simulated demonstration | Opt-in bounded slow/error endpoints, traffic script | Verified: traffic.txt reports 924 slow successes, 96 expected 500 responses, 0 unexpected failures |
| L7 | External email not required | Local Grafana alert evaluation | External email not required; local rule evaluation verified |

## Q2 Part D, deliverables, outcomes and marking audit

| ID | Requirement | Deliverable / verification | Status |
|---|---|---|---|
| Q2V1 | Demonstrate target status | Prometheus target screenshot + API output | Verified: target screenshot and API evidence |
| Q2V2 | All dashboard panels with data | Live dashboard screenshot | Verified: dashboard screenshot shows all four panels with data |
| Q2V3 | Alert rule and evaluation status | Rule configuration/API + screenshot | Verified: rule JSON, Firing status and screenshot |
| Q2V4 | Submit Prometheus config, dashboard JSON, screenshots, queries | prometheus/, grafana/, evidence/, docs/PROMQL.md | Complete: canonical configuration, actual JSON export, screenshots and explained queries |
| Q2O1 | Spring Boot metrics endpoint evidence | evidence/metrics.txt | Verified: evidence/metrics.txt |
| Q2O2 | Three queries and output screenshots | evidence/queries.json and screenshots | Verified: queries.json and all three query screenshots |
| Q2O3 | Short README reproducing monitoring | README.md | Complete: monitoring reproduction section in README |
| Q2E | Same Q1 application monitored, visualized and protected by latency rule | Runtime monitoring/alert evidence | Verified: same application monitored with live dashboard and firing latency alert |

| Q2 marking criterion | Marks | Mapping | Status |
|---|---:|---|---|
| Actuator and Prometheus metrics | 6 | M1-M2 | Verified: actual endpoint evidence |
| Prometheus scrape and target verification | 6 | M3-M4 | Verified: target UP |
| Three PromQL queries and interpretation | 8 | M5a-M5d | Verified: all queries executed, explained and captured |
| Grafana data source and panels | 15 | D1-D7 | Verified: live datasource OK, four data panels, real export |
| Alert configuration and demonstration | 10 | L1-L7 | Verified: one rule, 2m duration, traffic guard, Firing evidence |
| Documentation and evidence | 5 | Q2V1-Q2O3 | Complete locally: README, explanation, logs and screenshots |

## Examiner notes and constraints

| ID | Exact allowance / constraint | Handling |
|---|---|---|
| E1 | kube-prometheus-stack OR manual Prometheus/Grafana | Manual standard manifests/provisioning |
| E2 | In-cluster backend Service or documented in-cluster target | Fully qualified backend Service DNS |
| E3 | Equivalent working metric names allowed if documented | Verified: actual counter/bucket names match the paper; see evidence/metrics.txt and queries.json |
| E4 | Readiness exporter optional if unavailable; document absence | Verified: namespace-scoped kube-state-metrics and one Ready backend Pod in panel four |
| E5 | HPA is not required | No HPA requirement added |
| E6 | Default StorageClass; document missing provisioning fairly | PVC omits storageClassName |
| E7 | Working verifiable configuration, not file presence | Implementation and runtime statuses kept separate |

## Final audit

Every examination requirement and marking row above has been revisited.
Q1 and Q2 implementation, registry publication, actual Kubernetes execution,
MySQL persistence, all PromQL outputs, real Grafana dashboard export/import,
four data panels, and the two-minute Grafana latency alert demonstration are
verified by the mapped evidence. Controlled demo routes are disabled afterward.

GitHub submission verified:
- Fork branch ese/nirmal-singh-food-ordering pushed successfully.
- Mandatory examiner PR: https://github.com/atindeRR/SSED-ESE-Set-B/pull/15
- PR contains the required identity, deployment details, application URL and
  completed-task summary.
- Runtime recovery evidence confirms the latency rule returned to inactive
  (Normal) after controlled traffic ended, with demo routes disabled.

Remaining external submission step:
- The student must upload the fork URL, PR URL, source/configuration, README
  and genuine evidence on Moodle. Moodle submission has not been performed.

Historical verification limitation:
- The chronological fork-before-clone instruction cannot be retroactively
  proved from this checkout; the user reports a fork, GitHub confirms its
  instructor parent, and origin is the student fork.

No HPA, public cloud resource, external email delivery or different application
has been introduced as an examination requirement.
