#!/usr/bin/env python3
"""Generate controlled >1s API latency to demonstrate the Grafana latency alert."""
import concurrent.futures
import json
import sys
import time
import urllib.parse
import urllib.request
import base64

BASE_URL = "http://127.0.0.1:8081"
PROM_URL = "http://127.0.0.1:9090"
GRAFANA_URL = "http://127.0.0.1:3000"
DURATION_SECONDS = int(sys.argv[1]) if len(sys.argv) > 1 else 195


def hit_slow_menu(stop_at: float) -> int:
    count = 0
    while time.time() < stop_at:
        try:
            with urllib.request.urlopen(f"{BASE_URL}/api/menu?delayMs=1500", timeout=10) as r:
                r.read()
                count += 1
        except Exception:
            time.sleep(0.5)
    return count


def prom_query(expr: str) -> str:
    url = f"{PROM_URL}/api/v1/query?query={urllib.parse.quote(expr)}"
    with urllib.request.urlopen(url, timeout=5) as r:
        data = json.loads(r.read().decode())
    res = data.get("data", {}).get("result", [])
    return res[0]["value"][1] if res else "empty"


def grafana_alert_state() -> str:
    auth = base64.b64encode(b"admin:admin").decode()
    req = urllib.request.Request(
        f"{GRAFANA_URL}/api/prometheus/grafana/api/v1/rules",
        headers={"Authorization": f"Basic {auth}"},
    )
    with urllib.request.urlopen(req, timeout=5) as r:
        data = json.loads(r.read().decode())
    for g in data.get("data", {}).get("groups", []):
        for rule in g.get("rules", []):
            if rule.get("name") == "High API Response Latency":
                return f"state={rule.get('state')} health={rule.get('health')} lastEval={rule.get('lastEvaluation')}"
    return "not-found"


def main() -> None:
    start = time.time()
    stop_at = start + DURATION_SECONDS
    print(f"Generating controlled slow traffic (delayMs=1500) for {DURATION_SECONDS}s...")
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        futures = [pool.submit(hit_slow_menu, stop_at) for _ in range(4)]
        while time.time() < stop_at:
            elapsed = int(time.time() - start)
            p95 = prom_query("histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))")
            rps = prom_query('sum(rate(http_server_requests_seconds_count{uri!="/actuator/prometheus"}[2m]))')
            alert = grafana_alert_state()
            print(f"[+{elapsed:3d}s] p95={p95}s rps={rps} | {alert}", flush=True)
            if "state=firing" in alert:
                break
            time.sleep(20)
        total = sum(f.result() for f in futures)
    print(f"Completed {total} slow requests. Final alert status: {grafana_alert_state()}")


if __name__ == "__main__":
    main()
