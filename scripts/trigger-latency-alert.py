#!/usr/bin/env python3
"""
Triggers the 'Food Ordering High p95 Latency' Grafana alert (> 1s for 2m)
by sending mixed traffic where ~35% of requests hit /api/debug/slow?ms=1800
and ~65% hit /api/menu, keeping p95 well above 1.0s without starving Tomcat.
"""
import argparse
import concurrent.futures
import time
import urllib.error
import urllib.request


def hit(url: str) -> int:
    try:
        with urllib.request.urlopen(url, timeout=8) as resp:
            resp.read()
            return resp.status
    except urllib.error.HTTPError as e:
        return e.code
    except Exception:
        return 0


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--duration", type=int, default=240, help="Duration in seconds")
    parser.add_argument("--slow-ms", type=int, default=1800)
    args = parser.parse_args()

    base = args.base_url.rstrip("/")
    end_time = time.time() + args.duration
    i = 0
    print(f"Triggering p95 > 1s latency against {base} for {args.duration}s...")
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        while time.time() < end_time:
            if i % 3 == 0:
                pool.submit(hit, f"{base}/api/debug/slow?ms={args.slow_ms}")
            else:
                pool.submit(hit, f"{base}/api/menu")
            i += 1
            if i % 30 == 0:
                print(f"Dispatched {i} requests (remaining ~{int(end_time - time.time())}s)")
            time.sleep(0.35)
    print(f"Finished dispatching {i} requests.")


if __name__ == "__main__":
    main()
