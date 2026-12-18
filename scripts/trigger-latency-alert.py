#!/usr/bin/env python3
"""Trigger the 'Food Ordering High p95 Latency' Grafana alert rule deterministically.

Sends steady mixed traffic (~1.5 req/s) with ~35% directed to /api/debug/slow?ms=1800
so the 95th percentile HTTP response latency stays cleanly above 1.0 second for >2 minutes
without saturating Tomcat or causing probe failures.
"""
import argparse
import concurrent.futures
import random
import time
import urllib.error
import urllib.request


def hit(url: str, timeout: float = 8.0) -> tuple[int, float]:
    start = time.time()
    req = urllib.request.Request(url, method="GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            resp.read()
            return resp.status, time.time() - start
    except urllib.error.HTTPError as err:
        err.read()
        return err.code, time.time() - start
    except Exception:
        return 0, time.time() - start


def main() -> None:
    parser = argparse.ArgumentParser(description="Trigger p95 latency > 1s alert in Grafana")
    parser.add_argument("--url", default="http://localhost:30080", help="Base frontend/nginx URL")
    parser.add_argument("--duration", type=int, default=240, help="Duration in seconds (default 240s)")
    parser.add_argument("--delay-ms", type=int, default=1800, help="Controlled delay in ms")
    parser.add_argument("--slow-ratio", type=float, default=0.35, help="Fraction of requests to /api/debug/slow")
    args = parser.parse_args()

    base = args.url.rstrip("/")
    end_time = time.time() + args.duration
    sent = 0
    slow_count = 0

    print(
        f"[alert-demo] Driving slow traffic to {base} for {args.duration}s "
        f"(slow_ratio={args.slow_ratio:.0%}, delay={args.delay_ms}ms)..."
    )
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
        futures: list[concurrent.futures.Future] = []
        while time.time() < end_time:
            if random.random() < args.slow_ratio:
                url = f"{base}/api/debug/slow?ms={args.delay_ms}"
                slow_count += 1
            else:
                url = f"{base}/api/menu"
            futures.append(pool.submit(hit, url))
            sent += 1
            if sent % 25 == 0:
                print(f"[alert-demo] dispatched={sent} slow={slow_count}")
            time.sleep(0.65)

        for fut in futures:
            fut.result()

    print(f"[alert-demo] Completed. dispatched={sent} slow={slow_count}")


if __name__ == "__main__":
    main()
