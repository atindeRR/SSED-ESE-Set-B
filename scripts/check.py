import json
import os
import time
from pathlib import Path
import requests
from playwright.sync_api import sync_playwright

out = Path("evidence")
prom = "http://127.0.0.1:9090"
graf = "http://127.0.0.1:3000"
api = "http://127.0.0.1:8080"


def get(url, **kwargs):
    r = requests.get(url, timeout=10, **kwargs)
    r.raise_for_status()
    return r


def save(name, data):
    (out / name).write_text(json.dumps(data, indent=2), encoding="utf8")


with sync_playwright() as pw:
    browser = pw.chromium.launch()
    page = browser.new_page(viewport={"width": 1440, "height": 1050})
    page.goto("http://127.0.0.1:8081")
    page.get_by_text("Margherita Pizza").wait_for()
    page.screenshot(path=out / "menu.png")
    with page.expect_response("**/api/orders") as resp:
        page.get_by_role("button").first.click()
    order = resp.value.json()
    page.get_by_text(order["orderId"], exact=False).wait_for()
    save("order.json", order)
    (out / "order-id.txt").write_text(order["orderId"])
    page.screenshot(path=out / "order.png")
    save("health.json", get(api + "/health").json())
    metrics = get(api + "/actuator/prometheus").text
    (out / "metrics.txt").write_text(metrics)
    assert "http_server_requests_seconds_bucket" in metrics
    page.goto(api + "/actuator/prometheus")
    page.screenshot(path=out / "metrics.png")

    # Continuous controlled traffic exceeds the 0.2 requests/s guard.
    start = time.monotonic()
    while time.monotonic() - start < 210:
        get(api + "/test/slow")
    targets = get(prom + "/api/v1/targets").json()["data"]["activeTargets"]
    save("targets.json", targets)
    assert any(t["health"] == "up" for t in targets)
    page.goto(prom + "/targets")
    page.wait_for_timeout(3000)
    page.screenshot(path=out / "targets.png")
    for i, panel in enumerate(json.loads(Path("grafana/food.json").read_text())["panels"][:3]):
        query = panel["targets"][0]["expr"]
        response = get(prom + "/api/v1/query", params={"query": query})
        assert response.json()["data"]["result"]
        page.goto(response.url)
        page.screenshot(path=out / f"query-{i+1}.png")
        save(f"query-{i+1}.json", {"query": query, "output": response.json()})

    login = page.request.post(graf + "/login", data={"user": "admin", "password": os.environ["GF_PASS"]})
    assert login.ok
    dashboard = page.request.get(graf + "/api/dashboards/uid/food").json()["dashboard"]
    save("dashboard.json", dashboard)
    page.goto(graf + "/d/food/food-ordering-application-performance")
    page.wait_for_timeout(9000)
    page.screenshot(path=out / "dashboard.png")
    page.goto(graf + "/alerting/list")
    page.wait_for_timeout(6000)
    page.screenshot(path=out / "alert.png")
    page.goto(graf + "/alerting/grafana/food-slow/view")
    page.wait_for_timeout(4000)
    page.screenshot(path=out / "alert-detail.png")
    rules = page.request.get(graf + "/api/prometheus/grafana/api/v1/rules").json()
    save("rules.json", rules)
    assert any(r["state"] == "firing" for g in rules["data"]["groups"] for r in g["rules"]), rules
    browser.close()
