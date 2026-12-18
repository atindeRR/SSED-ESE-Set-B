# Architecture — Online Food Ordering System (Kubernetes & Monitoring)

## 1. Application Architecture (`food-ordering` Namespace)

```text
                        User / Browser / Examiner
                                   |
                   (NodePort :30088 or Ingress :80)
                                   |
                                   v
+-------------------------------------------------------------------------+
| Kubernetes Namespace: food-ordering                                     |
|                                                                         |
|  +-------------------------------------------------------------------+  |
|  | Ingress: food-ordering-ingress (nginx)                            |  |
|  |   /         --> Service: frontend:80                              |  |
|  |   /api      --> Service: backend:8080                             |  |
|  |   /actuator --> Service: backend:8080                             |  |
|  +-------------------------------------------------------------------+  |
|                                   |                                     |
|                                   v                                     |
|  +-------------------------------------------------------------------+  |
|  | Service: frontend (NodePort 80:30088)                             |  |
|  |   Deployment: frontend (1 replica)                                |  |
|  |   Container: anjaligurjar/food-ordering-frontend:latest           |  |
|  |     [Angular 18 Production Build served by Nginx Container]         |  |
|  |     - Static UI at /                                              |  |
|  |     - Reverse Proxy /api/      --> http://backend:8080/api/       |  |
|  |     - Reverse Proxy /actuator/ --> http://backend:8080/actuator/  |  |
|  +-------------------------------------------------------------------+  |
|                                   |                                     |
|                                   v                                     |
|  +-------------------------------------------------------------------+  |
|  | Service: backend (ClusterIP 8080)                                 |  |
|  |   Deployment: backend (1 replica)                                 |  |
|  |   InitContainer: wait-for-mysql (nc -z mysql 3306)                |  |
|  |   Container: anjaligurjar/food-ordering-backend:latest            |  |
|  |     [Java 17 + Spring Boot 3.3.5 + Actuator + Micrometer]         |  |
|  |     - ConfigMap: food-ordering-config (DB host, DB name, port)    |  |
|  |     - Secret:    mysql-secret (DB username, password)             |  |
|  |     - Probes:    Liveness & Readiness on GET /health              |  |
|  +-------------------------------------------------------------------+  |
|                                   |                                     |
|                     (Service DNS: mysql:3306)                           |
|                                   v                                     |
|  +-------------------------------------------------------------------+  |
|  | Service: mysql (ClusterIP 3306)                                   |  |
|  |   Deployment: mysql (1 replica, strategy: Recreate)               |  |
|  |   Container: mysql:8.0                                            |  |
|  |     - PersistentVolumeClaim: mysql-pvc (1Gi, ReadWriteOnce)       |  |
|  |     - Mounted at /var/lib/mysql --> Persistent Volume (hostPath)  |  |
|  +-------------------------------------------------------------------+  |
+-------------------------------------------------------------------------+
```

### Simplified Request Flow

```text
Angular Frontend
       |
       v
Nginx Container
       |
       v
Backend Spring Boot Service
       |
       v
MySQL Database
       |
       v
Persistent Volume
```

## 2. Monitoring & Alerting Architecture (`monitoring` Namespace)

```text
Spring Boot Actuator (/actuator/prometheus)     kube-state-metrics (:8080/metrics)
  [food-ordering/backend:8080]                    [monitoring/kube-state-metrics:8080]
       |                                               |
       +-----------------------+-----------------------+
                               |
                (15s Prometheus Scrape Interval)
                               |
                               v
+-------------------------------------------------------------------------+
| Kubernetes Namespace: monitoring                                        |
|                                                                         |
|  +-------------------------------------------------------------------+  |
|  | Service: prometheus (NodePort 9090:30090)                         |  |
|  |   Deployment: prometheus (prom/prometheus:v2.54.1)                |  |
|  |   ConfigMap:  prometheus-config                                   |  |
|  |   Scrapes:    backend.food-ordering.svc.cluster.local:8080        |  |
|  |               kube-state-metrics.monitoring.svc.cluster.local:8080|  |
|  +-------------------------------------------------------------------+  |
|                                   |                                     |
|                     (PromQL Queries / Datasource)                       |
|                                   v                                     |
|  +-------------------------------------------------------------------+  |
|  | Service: grafana (NodePort 30300:3000)                            |  |
|  |   Deployment: grafana (grafana/grafana:11.2.2)                    |  |
|  |   Datasource: Prometheus (http://prometheus.monitoring.svc...:9090|  |
|  |   Dashboard:  Food Ordering Application Performance (4 Panels)    |  |
|  |   Alert Rule: High HTTP Response Latency (P95 > 1s for 2m)        |  |
|  +-------------------------------------------------------------------+  |
+-------------------------------------------------------------------------+
```

### Simplified Monitoring Flow

```text
Spring Boot Actuator
       |
       v
Prometheus
       |
       v
Grafana
       |
       v
Dashboard and Alerting
```
