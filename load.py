"""Run against the lab profile via kubectl port-forward svc/backend 8081:8080."""
import time
import urllib.request
import urllib.error

def get(path):
    with urllib.request.urlopen('http://127.0.0.1:8081' + path, timeout=10) as response:
        return response.read()

start = time.monotonic()
count = 0
while time.monotonic() - start < 240:
    if count % 6 == 0:
        try:
            get('/lab/error')
        except urllib.error.HTTPError as error:
            if error.code != 500:
                raise
    get('/api/menu')
    get('/lab/slow')
    count += 1
    if count % 10 == 0:
        print(count, 'slow responses', round(time.monotonic()-start), 'seconds', flush=True)

