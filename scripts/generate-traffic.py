#!/usr/bin/env python3
"""
Generates realistic mixed baseline traffic against the Online Food Ordering System:
- GET /api/menu
- GET /health
- Occasional POST /api/orders
- Small controlled 5xx rate (~2%) via GET /api/debug/simulate-error so Query 3 / Panel 3 show non-zero data.
"""
import argparse
import json
import random
import time
import urllib.error
import urllib.request


def req(url: str, method: str = "GET", payload: dict | None = None) -> int:
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json"} if payload is not None else {}
    r = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=5) as resp:
            resp.read()
            return resp.status
    except urllib.error.HTTPError as e:
        return e.code
    except Exception:
        return 0


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--duration", type=int, default=150, help="Duration in seconds")
    parser.add_argument("--rps", type=float, default=4.0, help="Target requests per second")
    args = parser.parse_args()

    base = args.base_url.rstrip("/")
    end_time = time.time() + args.duration
    interval = 1.0 / max(0.2, args.rps)
    counts: dict[int, int] = {}
    total = 0

    print(f"Generating baseline traffic against {base} for {args.duration}s (~{args.rps} req/s)...")
    while time.time() < end_time:
        roll = random.random()
        if roll < 0.72:
            code = req(f"{base}/api/menu")
        elif roll < 0.90:
            code = req(f"{base}/health")
        elif roll < 0.96:
            code = req(
                f"{base}/api/orders",
                method="POST",
                payload={
                    "customerName": "Traffic Load User",
                    "items": [{"id": 1, "name": "Margherita Pizza", "price": 249, "quantity": 1}],
                },
            )
        else:
            code = req(f"{base}/api/debug/simulate-error")

        counts[code] = counts.get(code, 0) + 1
        total += 1
        if total % 50 == 0:
            print(f"Sent {total} requests | status counts={counts}")
        time.sleep(interval)

    print(f"Completed {total} requests | final status counts={counts}")


if __name__ == "__main__":
    main()
