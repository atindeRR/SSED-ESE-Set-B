"""Read-only health, connectivity and telemetry checks. Run after port-forwarding."""
import json
import urllib.parse
import urllib.request
from pathlib import Path


def read(url):
    with urllib.request.urlopen(url, timeout=10) as response:
        return response.read().decode()


def check(condition, label):
    if not condition:
        raise RuntimeError(label)
    print("PASS", label)


app = "http://127.0.0.1:18080"
api = "http://127.0.0.1:18081"
prom = "http://127.0.0.1:19090/api/v1"
check(json.loads(read(api + "/health"))["status"] == "ok", "Spring Boot health")
check(len(json.loads(read(app + "/api/menu"))) == 3, "Three menu items through Nginx")
samples = read(api + "/actuator/prometheus")
check("http_server_requests_seconds_bucket{" in samples, "HTTP latency histogram")
targets = json.loads(read(prom + "/targets"))["data"]["activeTargets"]
check(any(t["health"] == "up" and t["labels"]["job"] == "food-ordering-spring" for t in targets),
      "Prometheus target UP")
check(json.loads(read("http://127.0.0.1:13000/api/health"))["database"] == "ok", "Grafana health")
dashboard = Path(__file__).resolve().parents[1] / "grafana" / "dashboard.json"
for panel in json.loads(dashboard.read_text())["panels"]:
    expr = panel["targets"][0]["expr"].removesuffix(" or vector(0)")
    url = prom + "/query?" + urllib.parse.urlencode({"query": expr})
    result = json.loads(read(url))["data"]["result"]
    print(panel["title"], result[0]["value"][1] if result else "no matching series")
