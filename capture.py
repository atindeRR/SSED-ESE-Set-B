"""Collect screenshots from the live Kind deployment while forwards are active."""
import json
import os
from pathlib import Path
from urllib.parse import urlencode
from playwright.sync_api import sync_playwright

out = Path("evidence")
with sync_playwright() as pw:
    browser = pw.chromium.launch(channel="chrome", args=["--no-sandbox"])
    page = browser.new_page(viewport={"width": 1600, "height": 1150})

    def snap(name):
        page.wait_for_timeout(3000)
        page.screenshot(path=out / (name + ".png"), full_page=True)

    page.goto("http://127.0.0.1:8081/")
    page.get_by_role("button").first.click()
    page.get_by_text("Demo order received", exact=False).wait_for()
    snap("order")
    prom = "http://127.0.0.1:9090"
    page.goto(prom + "/targets")
    snap("targets")
    for idx, panel in enumerate(json.loads(Path("grafana/dashboard.json").read_text())["panels"][:3]):
        params = {"g0.expr": panel["targets"][0]["expr"], "g0.tab": "1", "g0.range_input": "30m"}
        page.goto(prom + "/query?" + urlencode(params))
        snap("promql-" + str(idx))
    grafana = "http://127.0.0.1:3000"
    login = page.request.post(grafana + "/login", data={"user": "admin", "password": os.environ["GRAFANA_PASS"]})
    assert login.ok
    page.goto(grafana + "/d/campus/food-ordering-application-performance?from=now-15m&to=now")
    page.get_by_text("HTTP requests per second", exact=True).first.wait_for()
    snap("dashboard")
    page.goto(grafana + "/alerting/list")
    snap("rules")
    page.goto(grafana + "/alerting/grafana/campus-latency/view")
    snap("latency")
    import time
    for attempt in range(18):
        result = page.request.get(grafana + "/api/prometheus/grafana/api/v1/rules")
        if result.ok:
            states = result.json()
            (out / "alert-states.json").write_text(json.dumps(states, indent=2))
            if any("SIMULATION" in rule.get("name", "") and rule.get("state") == "firing"
                   for group in states["data"]["groups"] for rule in group["rules"]):
                break
        time.sleep(10)
    page.goto(grafana + "/alerting/grafana/campus-simulation/view")
    snap("simulation")
    browser.close()

