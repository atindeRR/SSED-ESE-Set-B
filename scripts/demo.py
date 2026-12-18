"""Send bounded test traffic to local port-forwards with the opt-in demo routes enabled."""
import concurrent.futures
import time
import urllib.error
import urllib.request
from collections import Counter

API = "http://127.0.0.1:18081/internal/demo/"
MENU = "http://127.0.0.1:18080/api/menu"


def request(url, expected):
    try:
        with urllib.request.urlopen(url, timeout=8) as response:
            response.read()
            code = response.status
    except urllib.error.HTTPError as error:
        code = error.code
    if code != expected:
        raise RuntimeError(f"{url} returned {code}, expected {expected}")
    return code


def stream(url, expected, pause, stop):
    counts = Counter()
    while time.monotonic() < stop:
        counts[request(url, expected)] += 1
        time.sleep(pause)
    return counts


if __name__ == "__main__":
    request(API + "error", 503)
    request(MENU, 200)
    stop = time.monotonic() + 210
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
        tasks = [pool.submit(stream, API + "slow", 200, 0.4, stop) for _ in range(3)]
        tasks.append(pool.submit(stream, MENU, 200, 1, stop))
        tasks.append(pool.submit(stream, API + "error", 503, 15, stop))
        for task in tasks:
            print(dict(task.result()))
