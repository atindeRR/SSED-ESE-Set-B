#!/usr/bin/env python3
"""Generate realistic mixed baseline HTTP traffic against the Online Food Ordering app.

Populates Prometheus HTTP request rate, p95 latency histograms, and a small
percentage (~2%) of controlled 500 responses so Query 3 / Panel 3 show real data.
"""
import argparse
import json
import random
import time
import urllib.error
import urllib.request


def request(url: str, method: str = "GET", payload: dict | None = None, timeout: float = 5.0) -> int:
    data = None
    headers = {}
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            resp.read()
            return resp.status
    except urllib.error.HTTPError as err:
        err.read()
        return err.code
    except Exception:
        return 0


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate baseline traffic for SSED Set B monitoring")
    parser.add_argument("--url", default="http://localhost:30080", help="Base frontend/nginx URL")
    parser.add_argument("--duration", type=int, default=180, help="Duration in seconds")
    parser.add_argument("--rps", type=float, default=2.0, help="Target requests per second")
    args = parser.parse_args()

    base = args.url.rstrip("/")
    interval = 1.0 / max(args.rps, 0.2)
    end_time = time.time() + args.duration
    counts = {"2xx": 0, "5xx": 0, "other": 0}
    total = 0

    print(f"[baseline] Sending ~{args.rps:.1f} req/s to {base} for {args.duration}s...")
    while time.time() < end_time:
        roll = random.random()
        if roll < 0.60:
            code = request(f"{base}/api/menu")
        elif roll < 0.80:
            code = request(f"{base}/health")
        elif roll < 0.92:
            code = request(f"{base}/api/orders")
        elif roll < 0.97:
            code = request(
                f"{base}/api/orders",
                method="POST",
                payload={"items": [{"id": 1, "name": "Margherita Pizza", "price": 249}]},
            )
        else:
            code = request(f"{base}/api/debug/simulate-error")

        total += 1
        if 200 <= code < 300:
            counts["2xx"] += 1
        elif 500 <= code < 600:
            counts["5xx"] += 1
        else:
            counts["other"] += 1

        if total % 30 == 0:
            print(f"[baseline] sent={total} status_counts={counts}")
        time.sleep(interval)

    print(f"[baseline] Done. total={total} status_counts={counts}")


if __name__ == "__main__":
    main()
