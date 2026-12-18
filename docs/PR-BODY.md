# Pull request description

## Student
- Name: Nirmal Singh
- University roll number: 202401100400130

## Deployment
Online Food Ordering System deployed on a local Kind Kubernetes v1.35.0 cluster,
food-exam, in namespace food-ordering. The supplied Angular 18, Java 17 Spring
Boot and MySQL baseline is preserved. MySQL uses the default StorageClass and
a Bound 2Gi PVC, verified by retaining an SQL row across MySQL Pod replacement.

Application URL: http://localhost:30080 (local machine running the cluster).
This is a verified local URL, not a public endpoint; reproduction commands and
real screenshots/API outputs are included for remote review.

Images:
- itsapexdanav/food-ordering-frontend:exam
- itsapexdanav/food-ordering-backend:exam

## Completed examination work
- Q1: Multi-stage Docker builds and registry pushes; Namespace, three application
  Deployments, ClusterIP backend/MySQL Services, frontend NodePort, ConfigMap,
  generated Secret, persistent MySQL PVC, CPU/memory requests and limits,
  /health liveness/readiness probes, working menu retrieval and demo orders.
- Q2: Live Actuator/Micrometer histogram metrics, in-cluster Prometheus scrape
  with target UP, all three examination PromQL queries executed and explained,
  actual Grafana dashboard JSON export and four data panels including readiness
  from kube-state-metrics.
- Grafana High HTTP Response Latency rule: p95 > 1s with minimum traffic
  >0.1 req/s for 2 minutes, evaluated every 30 seconds. Controlled demonstration
  reached Firing; screenshot and API state are included. Demo routes disabled
  after capture.
- Original examination specification preserved in README, with reproduction
  commands, URLs, complete requirement mapping and final audit.
- Genuine browser screenshots and build/runtime evidence in evidence/.

## Validation
Both container builds passed; public registry manifests verified; all six Pods
Running/Ready; PVC Bound; MySQL persistence test passed; frontend browser order
passed; backend/DB health passed; real HTTP histogram metric names checked;
Prometheus config passed promtool; target UP; all four panel queries returned
finite data; Grafana datasource OK; actual provisioned dashboard exported;
one Grafana rule verified and demonstrated Firing.
Controlled test: 924 slow successes, 96 intentional 500 responses, zero
unexpected failures.

## Review and submission
See docs/REQUIREMENTS.md for every task, marking criterion and evidence mapping.
General Instruction 9 says Set A in the Set B paper; the supplied Set B fork
and instructor repository were used. Local URLs require the running cluster;
Prometheus/Grafana runtime storage is ephemeral and provisioned config is in Git.
The student will complete Moodle submission using the verified PR URL.
