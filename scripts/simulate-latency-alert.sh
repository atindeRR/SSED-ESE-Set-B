#!/usr/bin/env bash
set -euo pipefail

# Controlled simulation to demonstrate Grafana alert rule:
# "High Backend P95 Latency (> 1s for 2m)" transitioning from inactive -> pending -> firing.

cleanup() {
  echo "Cleaning up controlled simulation resources..."
  kubectl delete pod sim-latency -n monitoring --ignore-not-found=true >/dev/null 2>&1 || true
  kubectl delete svc sim-latency -n monitoring --ignore-not-found=true >/dev/null 2>&1 || true
  kubectl apply -f k8s/monitoring/02-prometheus.yaml >/dev/null 2>&1 || true
  for _ in $(seq 1 18); do
    if ! kubectl exec deployment/prometheus -n monitoring -- grep -q 'sim-latency-test' /etc/prometheus-config/prometheus.yml 2>/dev/null; then
      break
    fi
    sleep 5
  done
  if [ -n "${PROM_PF_PID:-}" ]; then
    curl -fsS -X POST http://127.0.0.1:9090/-/reload >/dev/null 2>&1 || true
    kill "$PROM_PF_PID" 2>/dev/null || true
  fi
  if [ -n "${GRAFANA_PF_PID:-}" ]; then
    kill "$GRAFANA_PF_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

kubectl port-forward -n monitoring svc/prometheus 9090:9090 >/tmp/pf-prom-sim.log 2>&1 &
PROM_PF_PID=$!
kubectl port-forward -n monitoring svc/grafana 3000:3000 >/tmp/pf-grafana-sim.log 2>&1 &
GRAFANA_PF_PID=$!
sleep 3

echo "1. Deploying temporary simulated high-latency metrics exporter in monitoring namespace..."
kubectl apply -f - <<'YAML'
apiVersion: v1
kind: Pod
metadata:
  name: sim-latency
  namespace: monitoring
  labels:
    app: sim-latency
spec:
  containers:
    - name: sim-latency
      image: python:3.12-alpine
      command:
        - python3
        - -c
        - |
          import http.server, threading, time
          count = 0
          def tick():
              global count
              while True:
                  time.sleep(1)
                  count += 10
          threading.Thread(target=tick, daemon=True).start()
          class H(http.server.BaseHTTPRequestHandler):
              def do_GET(self):
                  body = (
                      "# HELP http_server_requests_seconds Duration of HTTP server requests\n"
                      "# TYPE http_server_requests_seconds histogram\n"
                      f'http_server_requests_seconds_bucket{{method="POST",status="200",uri="/api/orders",le="0.5"}} 0\n'
                      f'http_server_requests_seconds_bucket{{method="POST",status="200",uri="/api/orders",le="1.0"}} 0\n'
                      f'http_server_requests_seconds_bucket{{method="POST",status="200",uri="/api/orders",le="2.0"}} {count}\n'
                      f'http_server_requests_seconds_bucket{{method="POST",status="200",uri="/api/orders",le="+Inf"}} {count}\n'
                      f'http_server_requests_seconds_sum{{method="POST",status="200",uri="/api/orders"}} {count * 1.8:.1f}\n'
                      f'http_server_requests_seconds_count{{method="POST",status="200",uri="/api/orders"}} {count}\n'
                  ).encode()
                  self.send_response(200)
                  self.send_header("Content-Type", "text/plain; version=0.0.4")
                  self.end_headers()
                  self.wfile.write(body)
              def log_message(self, *args): pass
          http.server.HTTPServer(("0.0.0.0", 9100), H).serve_forever()
      ports:
        - containerPort: 9100
---
apiVersion: v1
kind: Service
metadata:
  name: sim-latency
  namespace: monitoring
spec:
  selector:
    app: sim-latency
  ports:
    - port: 9100
      targetPort: 9100
YAML

kubectl wait --for=condition=Ready pod/sim-latency -n monitoring --timeout=90s

echo "2. Temporarily adding sim-latency scrape target to Prometheus and reloading..."
kubectl apply -f - <<'YAML'
apiVersion: v1
kind: ConfigMap
metadata:
  name: prometheus-config
  namespace: monitoring
data:
  prometheus.yml: |
    global:
      scrape_interval: 15s
      evaluation_interval: 15s
    scrape_configs:
      - job_name: prometheus
        static_configs:
          - targets: ['localhost:9090']
      - job_name: food-ordering-spring
        metrics_path: /actuator/prometheus
        static_configs:
          - targets: ['backend.food-ordering.svc.cluster.local:8080']
            labels:
              namespace: food-ordering
              service: backend
      - job_name: kube-state-metrics
        static_configs:
          - targets: ['kube-state-metrics.monitoring.svc.cluster.local:8080']
      - job_name: sim-latency-test
        static_configs:
          - targets: ['sim-latency.monitoring.svc.cluster.local:9100']
YAML

echo "2b. Waiting for kubelet ConfigMap sync and reloading Prometheus..."
for i in $(seq 1 18); do
  if kubectl exec deployment/prometheus -n monitoring -- grep -q 'sim-latency-test' /etc/prometheus-config/prometheus.yml 2>/dev/null; then
    break
  fi
  sleep 5
done
curl -fsS -X POST http://127.0.0.1:9090/-/reload
echo "3. Polling Grafana alert rule until state=firing (up to ~3.5 minutes due to for: 2m)..."

for attempt in $(seq 1 20); do
  sleep 15
  rc=0
  python3 - <<'PY' || rc=$?
import json, urllib.parse, urllib.request, base64

def get_prom(q):
    url = 'http://127.0.0.1:9090/api/v1/query?query=' + urllib.parse.quote(q)
    with urllib.request.urlopen(url) as r:
        res = json.load(r)['data']['result']
        return res[0]['value'][1] if res else 'N/A'

p95 = get_prom('histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))')
rate = get_prom('sum(rate(http_server_requests_seconds_count[2m]))')

req = urllib.request.Request('http://127.0.0.1:3000/api/prometheus/grafana/api/v1/rules')
req.add_header('Authorization', 'Basic ' + base64.b64encode(b'admin:admin').decode())
with urllib.request.urlopen(req) as r:
    groups = json.load(r)['data']['groups']
rule = groups[0]['rules'][0]
print(f"p95={p95}s | rate={rate} req/s | alert={rule['name']} | state={rule['state']} | health={rule['health']}")
if rule['state'] == 'firing':
    raise SystemExit(42)
PY
  if [ "$rc" -eq 42 ]; then
    echo "SUCCESS: Controlled alert rule reached FIRING state!"
    exit 0
  fi
done

echo "Alert did not reach firing state within timeout."
exit 1
