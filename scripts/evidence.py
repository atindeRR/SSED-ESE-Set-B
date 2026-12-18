"""End-to-end tests against the actual port-forwarded services on a CI runner."""
from datetime import datetime, timezone
import json
import math
from pathlib import Path
import sys
import threading
import time
from urllib.parse import urlencode

import requests
from playwright.sync_api import sync_playwright

out = Path("evidence")
app = "http://127.0.0.1:8082"
prom = "http://127.0.0.1:9090"
grafana = "http://127.0.0.1:13000"
api = "http://127.0.0.1:18080"
password = Path("monitoring/grafana.env").read_text().strip().split("=", 1)[1]


def save(name, data):
    (out / name).write_text(json.dumps(data, indent=2) + "\n")


def get(url, **kwargs):
    if url.startswith(grafana):
        kwargs["auth"] = ("admin", password)
    r = requests.get(url, timeout=10, **kwargs)
    r.raise_for_status()
    return r


def shot(name, delay=1200):
    page.wait_for_timeout(delay)
    page.screenshot(path=str(out / (name + ".png")), full_page=True)


def test_app():
    menu = get(app + "/api/menu").json()
    assert len(menu) == 3
    page.goto(app)
    page.get_by_text(menu[0]["name"]).first.wait_for()
    shot("menu")
    with page.expect_response("**/api/orders") as response:
        page.get_by_role("button", name="Place demo order").first.click()
    order = response.value.json()
    assert response.value.status == 201
    page.get_by_text(order["orderId"], exact=False).wait_for()
    shot("order")
    Path(".runtime/order").write_text(order["orderId"])
    invalid = requests.post(app + "/api/orders", json={"items":[{"id":-1}]}, timeout=10)
    assert invalid.status_code == 400
    health = get("http://127.0.0.1:8080/health").json()
    assert health["status"] == "ok"
    save("api.json", {"GET /api/menu": menu, "POST /api/orders": order,
                      "status": response.value.status, "invalid item": invalid.status_code,
                      "GET /health": health})


def generate_load():
    while not stop.is_set():
        assert get(api + "/test/slow").status_code == 200
        assert requests.get(api + "/test/error", timeout=8).status_code == 503
        get(app + "/api/menu")


def rule_state():
    groups = get(grafana + "/api/prometheus/grafana/api/v1/rules").json()["data"]["groups"]
    rules = [rule for group in groups for rule in group["rules"]
             if "Food ordering p95" in rule["name"]]
    assert rules, groups
    rule = rules[0]
    assert rule["health"] in ("ok", "unknown"), rule.get("lastError")
    print(rule["state"], rule["health"], rule.get("lastError", ""), flush=True)
    stamp = datetime.now(timezone.utc).isoformat(timespec="seconds")
    with (out / "states.txt").open("a") as log:
        print(stamp, rule["state"], rule["health"], file=log)
    save("rule-" + rule["state"] + ".json", rule)
    return rule["state"]


def alert_shot(state):
    page.goto(grafana + "/alerting/grafana/food-latency/view")
    shot("alert-" + state, 3500)


def test_metrics():
    for _ in range(30):
        get(app + "/api/menu")
        targets = get(prom + "/api/v1/targets").json()["data"]["activeTargets"]
        if len(targets) == 2 and all(t["health"] == "up" for t in targets):
            break
        time.sleep(3)
    else:
        raise AssertionError(targets)
    save("targets.json", targets)
    page.goto(prom + "/targets")
    shot("targets", 2600)
    page.goto(api + "/actuator/prometheus")
    page.wait_for_timeout(500)
    page.screenshot(path=str(out / "actuator.png"))
    dash = get(grafana + "/api/dashboards/uid/food-performance").json()
    save("dashboard-export.json", dash["dashboard"])
    save("alert-export.json", get(grafana + "/api/v1/provisioning/alert-rules/food-latency").json())
    login = page.request.post(grafana + "/login", data={"user":"admin", "password":password})
    assert login.ok
    page.goto(grafana + "/connections/datasources/edit/food-prom")
    shot("datasource", 3200)
    assert rule_state() == "inactive"
    alert_shot("baseline")
    page.goto(grafana + "/alerting/list")
    shot("rules-baseline", 3000)
    threading.Thread(target=generate_load, daemon=True).start()
    seen = set()
    for _ in range(50):
        time.sleep(5)
        state = rule_state()
        if state in ("pending", "firing") and state not in seen:
            alert_shot(state)
            seen.add(state)
        if state == "firing":
            break
    page.goto(grafana + "/alerting/list")
    shot("rules-final", 3000)
    lines = get(api + "/actuator/prometheus").text.splitlines()
    data = [line for line in lines if line.startswith("http_server_requests_seconds_")]
    assert any("_bucket" in line for line in data)
    (out / "http-metrics.txt").write_text("\n".join(data) + "\n")
    results = []
    for i, panel in enumerate(dash["dashboard"]["panels"], 1):
        expr = panel["targets"][0]["expr"]
        result = get(prom + "/api/v1/query", params={"query":expr}).json()["data"]["result"]
        results.append({"panel":panel["title"], "query":expr, "result":result})
        save("queries.json", results)
        if i <= 3:
            page.goto(prom + "/graph?" + urlencode({"g0.expr":expr,"g0.tab":"1","g0.range_input":"5m"}))
            shot("query-" + str(i), 2300)
    page.goto(grafana + dash["meta"]["url"] + "?from=now-5m&to=now&kiosk")
    shot("dashboard", 5500)
    page.goto(grafana + dash["meta"]["url"] + "?from=now-5m&to=now")
    shot("dashboard-full", 4500)
    assert all(r["result"] and math.isfinite(float(r["result"][0]["value"][1])) for r in results)
    assert float(results[1]["result"][0]["value"][1]) > 1
    assert float(results[2]["result"][0]["value"][1]) > 0
    assert int(results[3]["result"][0]["value"][1]) == 1
    assert seen == {"pending","firing"}, seen


stop = threading.Event()
with sync_playwright() as playwright:
    browser = playwright.chromium.launch(channel="chrome", headless=True)
    page = browser.new_page(viewport={"width": 1380,"height": 890})
    try:
        if sys.argv[1] == "app":
            test_app()
        else:
            test_metrics()
    finally:
        stop.set()
        browser.close()
