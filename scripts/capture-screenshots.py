#!/usr/bin/env python3
"""
Captures genuine browser and terminal-output screenshots for SSED ESE Set B evidence.
Reads Grafana credentials at runtime from Kubernetes Secret without storing them on disk.
"""
import base64
import html
import os
import subprocess
import sys
import time
from playwright.sync_api import sync_playwright

CHROME_PATH = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
SCREENSHOT_DIR = os.path.join(os.getcwd(), "screenshots")


def get_grafana_auth():
    user_b64 = subprocess.check_output(
        ["kubectl", "get", "secret", "grafana-admin-secret", "-n", "monitoring",
         "-o", "jsonpath={.data.GF_SECURITY_ADMIN_USER}"],
        text=True,
    ).strip()
    pwd_b64 = subprocess.check_output(
        ["kubectl", "get", "secret", "grafana-admin-secret", "-n", "monitoring",
         "-o", "jsonpath={.data.GF_SECURITY_ADMIN_PASSWORD}"],
        text=True,
    ).strip()
    return (
        base64.b64decode(user_b64).decode("utf-8"),
        base64.b64decode(pwd_b64).decode("utf-8"),
    )


def render_terminal_png(page, title: str, command: str, output_text: str, out_file: str):
    escaped_cmd = html.escape(command)
    escaped_out = html.escape(output_text)
    doc = f"""<!doctype html>
<html>
<head>
<meta charset="utf-8">
<style>
  body {{
    margin: 0;
    padding: 24px;
    background: #0f172a;
    font-family: 'Cascadia Code', 'Consolas', 'Courier New', monospace;
  }}
  .win {{
    background: #0b1220;
    border: 1px solid #334155;
    border-radius: 10px;
    box-shadow: 0 20px 50px rgba(0,0,0,0.55);
    overflow: hidden;
  }}
  .bar {{
    background: #1e293b;
    color: #e2e8f0;
    padding: 10px 16px;
    font-size: 13px;
    display: flex;
    justify-content: space-between;
    border-bottom: 1px solid #334155;
  }}
  .dots {{ color: #94a3b8; letter-spacing: 3px; }}
  .content {{
    padding: 18px 20px;
    color: #e2e8f0;
    font-size: 13.5px;
    line-height: 1.48;
    white-space: pre-wrap;
    word-break: break-word;
  }}
  .prompt {{ color: #38bdf8; font-weight: bold; }}
  .cmd {{ color: #fde047; }}
</style>
</head>
<body>
  <div class="win">
    <div class="bar"><span>Windows PowerShell — {html.escape(title)}</span><span class="dots">● ● ●</span></div>
    <div class="content"><span class="prompt">PS C:\\SSED-ESE-Set-B&gt;</span> <span class="cmd">{escaped_cmd}</span>\n\n{escaped_out}</div>
  </div>
</body>
</html>"""
    page.set_content(doc, wait_until="load")
    page.set_viewport_size({"width": 1360, "height": 760})
    h = page.evaluate("() => Math.min(Math.max(document.body.scrollHeight + 20, 420), 1400)")
    page.set_viewport_size({"width": 1360, "height": int(h)})
    page.screenshot(path=os.path.join(SCREENSHOT_DIR, out_file), full_page=True)
    print(f"Saved {out_file}")


def run_ps(cmd: str) -> str:
    proc = subprocess.run(
        ["powershell", "-NoProfile", "-Command", cmd],
        capture_output=True,
        text=True,
        timeout=30,
    )
    out = (proc.stdout or "") + (("\n" + proc.stderr) if proc.stderr else "")
    return out.strip()


def grafana_login(page):
    user, pwd = get_grafana_auth()
    page.goto("http://localhost:3003/login", wait_until="networkidle", timeout=30000)
    if "/login" in page.url:
        page.fill('input[name="user"]', user)
        page.fill('input[name="password"]', pwd)
        page.click('button[type="submit"]')
        page.wait_for_url(lambda url: "/login" not in url, timeout=20000)
        time.sleep(2)


def capture_batch_1():
    os.makedirs(SCREENSHOT_DIR, exist_ok=True)
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=CHROME_PATH, headless=True)
        context = browser.new_context(viewport={"width": 1440, "height": 900})
        page = context.new_page()

        # 01-github-fork.png
        page.goto("https://github.com/KRISH2104NA/SSED-ESE-Set-B", wait_until="networkidle", timeout=30000)
        time.sleep(2)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "01-github-fork.png"))
        print("Saved 01-github-fork.png")

        # 03-dockerhub-frontend.png & 04-dockerhub-backend.png
        for fname, url in [
            ("03-dockerhub-frontend.png", "https://hub.docker.com/r/krishnav2104/food-ordering-frontend/tags"),
            ("04-dockerhub-backend.png", "https://hub.docker.com/r/krishnav2104/food-ordering-backend/tags"),
        ]:
            page.goto(url, wait_until="domcontentloaded", timeout=30000)
            time.sleep(5)
            page.screenshot(path=os.path.join(SCREENSHOT_DIR, fname))
            print(f"Saved {fname}")

        # Terminal screenshots (02, 05..10)
        term_specs = [
            ("02-docker-images.png", "Docker Images",
             "docker images --filter 'reference=krishnav2104/food-ordering*'",
             run_ps("docker images --filter 'reference=krishnav2104/food-ordering*'")),
            ("05-kubernetes-namespace.png", "Kubernetes Namespaces",
             "kubectl get namespaces",
             run_ps("kubectl get namespaces")),
            ("06-running-pods.png", "Running Pods",
             "kubectl get pods -n food-ordering -o wide; kubectl get pods -n monitoring -o wide",
             run_ps("kubectl get pods -n food-ordering -o wide; Write-Output ''; kubectl get pods -n monitoring -o wide")),
            ("07-kubernetes-services.png", "Kubernetes Services",
             "kubectl get svc -n food-ordering; kubectl get svc -n monitoring",
             run_ps("kubectl get svc -n food-ordering; Write-Output ''; kubectl get svc -n monitoring")),
            ("08-deployments.png", "Kubernetes Deployments",
             "kubectl get deployments -n food-ordering; kubectl get deployments -n monitoring",
             run_ps("kubectl get deployments -n food-ordering; Write-Output ''; kubectl get deployments -n monitoring")),
            ("09-pvc-bound.png", "MySQL PersistentVolumeClaim",
             "kubectl get pvc,pv -n food-ordering",
             run_ps("kubectl get pvc -n food-ordering; Write-Output ''; kubectl get pv | Select-String 'mysql-pvc|NAME'")),
            ("10-configmap-secret.png", "ConfigMap and Secret (Metadata Only)",
             "kubectl get configmap,secret -n food-ordering; kubectl describe configmap food-ordering-config -n food-ordering",
             run_ps("kubectl get configmap,secret -n food-ordering; Write-Output ''; kubectl describe configmap food-ordering-config -n food-ordering")),
        ]
        for fname, title, cmd, out in term_specs:
            render_terminal_png(page, title, cmd, out, fname)

        # Reset viewport for browser captures
        page.set_viewport_size({"width": 1440, "height": 900})

        # 11-frontend-menu.png
        page.goto("http://localhost:8088/", wait_until="networkidle", timeout=30000)
        page.wait_for_selector("article h2", timeout=15000)
        time.sleep(1)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "11-frontend-menu.png"), full_page=True)
        print("Saved 11-frontend-menu.png")

        # 12-successful-order.png (click Place Demo Order)
        page.click("article button")
        page.wait_for_selector(".notice", timeout=15000)
        time.sleep(1.5)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "12-successful-order.png"), full_page=True)
        print("Saved 12-successful-order.png")

        # 13-backend-health.png
        page.goto("http://localhost:8088/health", wait_until="networkidle", timeout=20000)
        time.sleep(0.5)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "13-backend-health.png"))
        print("Saved 13-backend-health.png")

        # 14-actuator-prometheus.png
        page.goto("http://localhost:8088/actuator/prometheus", wait_until="networkidle", timeout=20000)
        time.sleep(0.5)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "14-actuator-prometheus.png"))
        print("Saved 14-actuator-prometheus.png")

        # 15-prometheus-target-up.png
        page.goto("http://localhost:9091/targets", wait_until="networkidle", timeout=20000)
        time.sleep(2)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "15-prometheus-target-up.png"), full_page=True)
        print("Saved 15-prometheus-target-up.png")

        # 16, 17, 18 PromQL screenshots
        import urllib.parse
        promql_shots = [
            ("16-promql-request-rate.png", "sum(rate(http_server_requests_seconds_count[5m]))"),
            ("17-promql-p95-latency.png", "histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))"),
            ("18-promql-5xx-errors.png", 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'),
        ]
        for fname, expr in promql_shots:
            q = urllib.parse.quote(expr, safe="")
            page.goto(f"http://localhost:9091/graph?g0.expr={q}&g0.tab=0&g0.range_input=15m",
                      wait_until="networkidle", timeout=20000)
            time.sleep(2.5)
            page.screenshot(path=os.path.join(SCREENSHOT_DIR, fname), full_page=True)
            print(f"Saved {fname}")

        # Grafana login + 19, 20, 21
        grafana_login(page)
        page.goto("http://localhost:3003/connections/datasources/edit/prometheus-food-ordering",
                  wait_until="networkidle", timeout=25000)
        time.sleep(2.5)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "19-grafana-datasource.png"), full_page=True)
        print("Saved 19-grafana-datasource.png")

        page.goto("http://localhost:3003/d/food-ordering-perf/food-ordering-application-performance?orgId=1&from=now-15m&to=now",
                  wait_until="networkidle", timeout=25000)
        time.sleep(4)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "20-grafana-dashboard.png"), full_page=True)
        print("Saved 20-grafana-dashboard.png")

        page.goto("http://localhost:3003/alerting/grafana/high-backend-p95-latency/view",
                  wait_until="networkidle", timeout=25000)
        time.sleep(3)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "21-grafana-alert-rule.png"), full_page=True)
        print("Saved 21-grafana-alert-rule.png")

        browser.close()


def capture_alert_state_shot(fname: str):
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=CHROME_PATH, headless=True)
        context = browser.new_context(viewport={"width": 1440, "height": 900})
        page = context.new_page()
        grafana_login(page)
        page.goto("http://localhost:3003/alerting/grafana/high-backend-p95-latency/view",
                  wait_until="networkidle", timeout=25000)
        time.sleep(2.5)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, fname), full_page=True)
        print(f"Saved {fname}")
        browser.close()


def capture_pr_and_push_shots(pr_url: str):
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=CHROME_PATH, headless=True)
        context = browser.new_context(viewport={"width": 1440, "height": 900})
        page = context.new_page()
        render_terminal_png(
            page,
            "Git Status, Remote & Final Push",
            "git remote -v; git log -n 5 --oneline; git status -s",
            run_ps("git remote -v; Write-Output ''; git log -n 5 --oneline; Write-Output ''; git status -s"),
            "24-github-final-push.png",
        )
        page.set_viewport_size({"width": 1440, "height": 900})
        page.goto(pr_url, wait_until="networkidle", timeout=30000)
        time.sleep(2)
        page.screenshot(path=os.path.join(SCREENSHOT_DIR, "25-github-pull-request.png"))
        print("Saved 25-github-pull-request.png")
        browser.close()


if __name__ == "__main__":
    mode = sys.argv[1] if len(sys.argv) > 1 else "batch1"
    if mode == "batch1":
        capture_batch_1()
    elif mode == "alert":
        capture_alert_state_shot(sys.argv[2])
    elif mode == "pr":
        capture_pr_and_push_shots(sys.argv[2])
