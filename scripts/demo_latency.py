"""Generate a bounded latency test against the local Campus Eats Kind deployment."""
import argparse
import json
import subprocess
import tempfile
import time
from concurrent.futures import ThreadPoolExecutor
from urllib.request import Request, urlopen


def send_orders(item, deadline):
    payload = json.dumps({"items": [item]}).encode()
    count = 0
    while time.monotonic() < deadline:
        request = Request("http://127.0.0.1:18080/api/orders", data=payload,
                          headers={"Content-Type": "application/json"})
        with urlopen(request, timeout=15) as response:
            json.load(response)["orderId"]
        count += 1
        time.sleep(0.35)
    return count


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--context", default="kind-campus-eats")
    parser.add_argument("--seconds", type=int, default=240, choices=range(165, 361),
                        metavar="165..360")
    args = parser.parse_args()
    with urlopen("http://127.0.0.1:18080/api/menu", timeout=5) as response:
        item = json.load(response)[0]

    # The lab database holds this table lock for two seconds per cycle.
    # MySQL releases session locks on disconnect, including on interruption.
    cycle = "LOCK TABLES food_orders WRITE; DO SLEEP(2); UNLOCK TABLES; DO SLEEP(0.2);\n"
    command = ["kubectl", "--context", args.context, "-n", "food-ordering", "exec", "-i",
               "deploy/mysql", "--", "sh", "-c",
               'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot "$MYSQL_DATABASE"']
    with tempfile.TemporaryFile() as sql:
        sql.write((cycle * int(args.seconds / 2.2)).encode())
        sql.seek(0)
        with subprocess.Popen(command, stdin=sql) as lock:
            try:
                deadline = time.monotonic() + args.seconds
                with ThreadPoolExecutor(max_workers=3) as pool:
                    workers = [pool.submit(send_orders, item, deadline) for _ in range(3)]
                    print("Completed demo orders:", sum(job.result() for job in workers))
                if lock.wait(timeout=30):
                    raise RuntimeError("MySQL latency test failed")
            finally:
                if lock.poll() is None:
                    lock.terminate()


if __name__ == "__main__":
    main()
