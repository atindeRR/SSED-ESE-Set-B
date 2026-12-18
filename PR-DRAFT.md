# Deploy and monitor Campus Eats on Kubernetes (AI316B Set B)

**Student** Ity Gaur

**University roll number** 202401100400101

**Fork** https://github.com/ItyGaur/SSED-ESE-Set-B

The Angular client proxies menu and order requests to Spring Boot. Orders persist in MySQL on a Kubernetes volume. The local K3s cluster serves the app at http://127.0.0.1:18081 on the demonstration machine.

Prometheus scrapes Micrometer every 10 seconds. Grafana displays request rate, p95 latency, HTTP 5xx rate and backend scrape availability. A controlled slow-order test exercises the two-minute latency alert.

See [setup and results](README.md), [order confirmation](evidence/order.png), [persistence check](evidence/persistence.txt), [dashboard](evidence/dashboard.png) and [alert](evidence/alert.png).

**Docker Hub images (1.0)**  [Frontend](https://hub.docker.com/r/itygaur23/ssed-set-b-frontend/tags) · [Backend](https://hub.docker.com/r/itygaur23/ssed-set-b-backend/tags) · [Verified digests](evidence/docker-hub.json)
