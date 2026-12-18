#!/usr/bin/env python3
"""
Configures Grafana dashboard ('Food Ordering Application Performance') and
Grafana-managed alert rule ('High Backend P95 Response Latency') using the
Grafana HTTP API, then exports both configurations into grafana/.
"""
import base64
import json
import os
import subprocess
import sys
import requests

GRAFANA_URL = os.environ.get("GRAFANA_URL", "http://localhost:3003")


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
    user = base64.b64decode(user_b64).decode("utf-8")
    pwd = base64.b64decode(pwd_b64).decode("utf-8")
    return (user, pwd)


def main():
    auth = get_grafana_auth()
    session = requests.Session()
    session.auth = auth
    session.headers.update({"Content-Type": "application/json"})

    # 1. Verify Prometheus datasource
    ds_resp = session.get(f"{GRAFANA_URL}/api/datasources/uid/prometheus-food-ordering", timeout=10)
    ds_resp.raise_for_status()
    ds = ds_resp.json()
    print(f"Verified Grafana Datasource: name={ds['name']}, uid={ds['uid']}, url={ds['url']}")

    health_resp = session.get(f"{GRAFANA_URL}/api/datasources/uid/prometheus-food-ordering/health", timeout=10)
    print(f"Datasource health: {health_resp.status_code} {health_resp.text}")

    # 2. Ensure Folder exists
    folder_uid = "food-ordering-folder"
    f_get = session.get(f"{GRAFANA_URL}/api/folders/{folder_uid}", timeout=10)
    if f_get.status_code == 404:
        f_create = session.post(
            f"{GRAFANA_URL}/api/folders",
            json={"uid": folder_uid, "title": "Food Ordering Monitoring"},
            timeout=10,
        )
        f_create.raise_for_status()
        print("Created Grafana folder: Food Ordering Monitoring")
    else:
        f_get.raise_for_status()
        print("Using existing Grafana folder: Food Ordering Monitoring")

    # 3. Create / update Dashboard
    dashboard_payload = {
        "dashboard": {
            "id": None,
            "uid": "food-ordering-perf",
            "title": "Food Ordering Application Performance",
            "tags": ["food-ordering", "spring-boot", "prometheus", "kubernetes"],
            "timezone": "browser",
            "schemaVersion": 39,
            "refresh": "10s",
            "time": {"from": "now-15m", "to": "now"},
            "panels": [
                {
                    "id": 1,
                    "type": "timeseries",
                    "title": "HTTP Request Rate Over Time",
                    "description": "Total HTTP request rate across all Spring Boot endpoints (requests/sec).",
                    "gridPos": {"h": 9, "w": 12, "x": 0, "y": 0},
                    "datasource": {"type": "prometheus", "uid": "prometheus-food-ordering"},
                    "targets": [
                        {
                            "refId": "A",
                            "expr": "sum(rate(http_server_requests_seconds_count[5m]))",
                            "legendFormat": "Total Request Rate",
                            "range": True,
                        },
                        {
                            "refId": "B",
                            "expr": "sum by (uri) (rate(http_server_requests_seconds_count{uri!~\"/actuator.*\"}[5m]))",
                            "legendFormat": "{{uri}}",
                            "range": True,
                        },
                    ],
                    "fieldConfig": {
                        "defaults": {
                            "unit": "reqps",
                            "min": 0,
                            "custom": {"drawStyle": "line", "lineWidth": 2, "fillOpacity": 15},
                            "thresholds": {
                                "mode": "absolute",
                                "steps": [{"color": "green", "value": None}],
                            },
                        },
                        "overrides": [],
                    },
                    "options": {
                        "legend": {"displayMode": "table", "placement": "bottom", "calcs": ["lastNotNull", "max"]},
                        "tooltip": {"mode": "multi"},
                    },
                },
                {
                    "id": 2,
                    "type": "timeseries",
                    "title": "95th Percentile HTTP Response Latency",
                    "description": "P95 HTTP request latency calculated from Micrometer histogram buckets. Alert threshold = 1.0s.",
                    "gridPos": {"h": 9, "w": 12, "x": 12, "y": 0},
                    "datasource": {"type": "prometheus", "uid": "prometheus-food-ordering"},
                    "targets": [
                        {
                            "refId": "A",
                            "expr": "histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))",
                            "legendFormat": "P95 Latency (5m)",
                            "range": True,
                        },
                        {
                            "refId": "B",
                            "expr": "histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))",
                            "legendFormat": "P95 Latency (2m Alert Window)",
                            "range": True,
                        },
                    ],
                    "fieldConfig": {
                        "defaults": {
                            "unit": "s",
                            "min": 0,
                            "custom": {
                                "drawStyle": "line",
                                "lineWidth": 2,
                                "fillOpacity": 15,
                                "thresholdsStyle": {"mode": "line"},
                            },
                            "thresholds": {
                                "mode": "absolute",
                                "steps": [
                                    {"color": "green", "value": None},
                                    {"color": "yellow", "value": 0.5},
                                    {"color": "red", "value": 1.0},
                                ],
                            },
                        },
                        "overrides": [],
                    },
                    "options": {
                        "legend": {"displayMode": "table", "placement": "bottom", "calcs": ["lastNotNull", "max"]},
                        "tooltip": {"mode": "multi"},
                    },
                },
                {
                    "id": 3,
                    "type": "timeseries",
                    "title": "HTTP 5xx Response Rate",
                    "description": "Rate of HTTP 5xx server errors per second.",
                    "gridPos": {"h": 9, "w": 12, "x": 0, "y": 9},
                    "datasource": {"type": "prometheus", "uid": "prometheus-food-ordering"},
                    "targets": [
                        {
                            "refId": "A",
                            "expr": 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))',
                            "legendFormat": "HTTP 5xx Error Rate",
                            "range": True,
                        }
                    ],
                    "fieldConfig": {
                        "defaults": {
                            "unit": "reqps",
                            "min": 0,
                            "custom": {"drawStyle": "line", "lineWidth": 2, "fillOpacity": 20},
                            "thresholds": {
                                "mode": "absolute",
                                "steps": [
                                    {"color": "green", "value": None},
                                    {"color": "red", "value": 0.01},
                                ],
                            },
                        },
                        "overrides": [],
                    },
                    "options": {
                        "legend": {"displayMode": "table", "placement": "bottom", "calcs": ["lastNotNull", "max"]},
                        "tooltip": {"mode": "multi"},
                    },
                },
                {
                    "id": 4,
                    "type": "timeseries",
                    "title": "Backend Pod Availability and Readiness",
                    "description": "Readiness status of backend Pods in food-ordering namespace via kube-state-metrics (1 = Ready, 0 = Not Ready).",
                    "gridPos": {"h": 9, "w": 12, "x": 12, "y": 9},
                    "datasource": {"type": "prometheus", "uid": "prometheus-food-ordering"},
                    "targets": [
                        {
                            "refId": "A",
                            "expr": 'kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}',
                            "legendFormat": "{{pod}} Ready",
                            "range": True,
                        }
                    ],
                    "fieldConfig": {
                        "defaults": {
                            "unit": "short",
                            "min": 0,
                            "max": 1.2,
                            "decimals": 0,
                            "custom": {"drawStyle": "line", "lineWidth": 2, "fillOpacity": 20},
                            "thresholds": {
                                "mode": "absolute",
                                "steps": [
                                    {"color": "red", "value": None},
                                    {"color": "green", "value": 1},
                                ],
                            },
                        },
                        "overrides": [],
                    },
                    "options": {
                        "legend": {"displayMode": "table", "placement": "bottom", "calcs": ["lastNotNull"]},
                        "tooltip": {"mode": "multi"},
                    },
                },
            ],
        },
        "folderUid": folder_uid,
        "overwrite": True,
    }

    db_resp = session.post(f"{GRAFANA_URL}/api/dashboards/db", json=dashboard_payload, timeout=15)
    db_resp.raise_for_status()
    print(f"Created/Updated Dashboard: {db_resp.json()}")

    # Export actual saved dashboard JSON
    exported = session.get(f"{GRAFANA_URL}/api/dashboards/uid/food-ordering-perf", timeout=15)
    exported.raise_for_status()
    with open("grafana/food-ordering-dashboard.json", "w", encoding="utf-8") as f:
        json.dump(exported.json()["dashboard"], f, indent=2)
    print("Exported dashboard JSON to grafana/food-ordering-dashboard.json")

    # 4. Create / update Grafana-managed Alert Rule
    rule_uid = "high-backend-p95-latency"
    existing_rule = session.get(f"{GRAFANA_URL}/api/v1/provisioning/alert-rules/{rule_uid}", timeout=10)
    if existing_rule.status_code == 200:
        session.delete(f"{GRAFANA_URL}/api/v1/provisioning/alert-rules/{rule_uid}", timeout=10)

    # First ensure rule group interval is 30s
    alert_rule_payload = {
        "uid": rule_uid,
        "title": "High Backend P95 Response Latency",
        "ruleGroup": "food-ordering-slo-alerts",
        "folderUID": folder_uid,
        "noDataState": "OK",
        "execErrState": "Error",
        "for": "2m",
        "orgID": 1,
        "condition": "E",
        "annotations": {
            "summary": "Backend P95 HTTP response latency exceeded 1.0s for 2 consecutive minutes",
            "description": "Triggered when P95 latency > 1s AND request rate >= 0.1 req/s (prevents false alerts on zero traffic).",
            "__dashboardUid__": "food-ordering-perf",
            "__panelId__": "2",
        },
        "labels": {
            "severity": "warning",
            "service": "food-ordering-backend",
            "namespace": "food-ordering",
        },
        "data": [
            {
                "refId": "A",
                "queryType": "",
                "relativeTimeRange": {"from": 300, "to": 0},
                "datasourceUid": "prometheus-food-ordering",
                "model": {
                    "expr": "histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))",
                    "instant": True,
                    "intervalMs": 1000,
                    "maxDataPoints": 43200,
                    "refId": "A",
                },
            },
            {
                "refId": "B",
                "queryType": "",
                "relativeTimeRange": {"from": 300, "to": 0},
                "datasourceUid": "prometheus-food-ordering",
                "model": {
                    "expr": "sum(rate(http_server_requests_seconds_count[2m]))",
                    "instant": True,
                    "intervalMs": 1000,
                    "maxDataPoints": 43200,
                    "refId": "B",
                },
            },
            {
                "refId": "C",
                "queryType": "",
                "relativeTimeRange": {"from": 300, "to": 0},
                "datasourceUid": "__expr__",
                "model": {
                    "type": "reduce",
                    "expression": "A",
                    "reducer": "last",
                    "settings": {"mode": "replaceNN", "replaceWithValue": 0},
                    "refId": "C",
                },
            },
            {
                "refId": "D",
                "queryType": "",
                "relativeTimeRange": {"from": 300, "to": 0},
                "datasourceUid": "__expr__",
                "model": {
                    "type": "reduce",
                    "expression": "B",
                    "reducer": "last",
                    "settings": {"mode": "replaceNN", "replaceWithValue": 0},
                    "refId": "D",
                },
            },
            {
                "refId": "E",
                "queryType": "",
                "relativeTimeRange": {"from": 300, "to": 0},
                "datasourceUid": "__expr__",
                "model": {
                    "type": "math",
                    "expression": "$C > 1 && $D >= 0.1",
                    "refId": "E",
                },
            },
        ],
    }

    ar_resp = session.post(
        f"{GRAFANA_URL}/api/v1/provisioning/alert-rules",
        headers={"X-Disable-Provenance": "true"},
        json=alert_rule_payload,
        timeout=15,
    )
    if ar_resp.status_code >= 400:
        print(f"Alert rule creation failed: {ar_resp.status_code} {ar_resp.text}", file=sys.stderr)
        sys.exit(1)
    print(f"Created Alert Rule: {ar_resp.json()['title']} (uid={ar_resp.json()['uid']})")

    # Update rule group evaluation interval to 30s
    group_resp = session.get(
        f"{GRAFANA_URL}/api/v1/provisioning/folder/{folder_uid}/rule-groups/food-ordering-slo-alerts",
        timeout=10,
    )
    group_resp.raise_for_status()
    group_data = group_resp.json()
    group_data["interval"] = 30
    group_put = session.put(
        f"{GRAFANA_URL}/api/v1/provisioning/folder/{folder_uid}/rule-groups/food-ordering-slo-alerts",
        headers={"X-Disable-Provenance": "true"},
        json=group_data,
        timeout=15,
    )
    group_put.raise_for_status()
    print(f"Updated rule group evaluation interval to {group_put.json().get('interval')}s")

    # Export alert rule JSON
    with open("grafana/food-ordering-alert-rule.json", "w", encoding="utf-8") as f:
        json.dump(group_put.json(), f, indent=2)
    print("Exported alert rule configuration to grafana/food-ordering-alert-rule.json")


if __name__ == "__main__":
    main()
