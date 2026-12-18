#!/usr/bin/env python3
"""
Generates SSED_ESE_Set_B_Report.docx and SSED_ESE_Set_B_Report.pdf
with cover page, implementation details, real observed command outputs,
PromQL explanations, alert lifecycle demonstration, and embedded screenshots.
"""
import argparse
import os
from datetime import datetime
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import inch
from reportlab.lib import colors
from reportlab.platypus import (
    SimpleDocTemplate,
    Paragraph,
    Spacer,
    Image as RLImage,
    PageBreak,
    Table,
    TableStyle,
)
from PIL import Image as PILImage


SCREENSHOT_CAPTIONS = [
    ("01-github-fork.png", "Figure 1: Forked GitHub Repository (KRISH2104NA/SSED-ESE-Set-B)"),
    ("02-docker-images.png", "Figure 2: Multi-stage Docker Images Built Locally"),
    ("03-dockerhub-frontend.png", "Figure 3: Frontend Image Published on Docker Hub (v1)"),
    ("04-dockerhub-backend.png", "Figure 4: Backend Image Published on Docker Hub (v1)"),
    ("05-kubernetes-namespace.png", "Figure 5: Kubernetes Namespaces (food-ordering & monitoring)"),
    ("06-running-pods.png", "Figure 6: Running Pods in food-ordering and monitoring Namespaces"),
    ("07-kubernetes-services.png", "Figure 7: Kubernetes Services (ClusterIP and NodePort)"),
    ("08-deployments.png", "Figure 8: Kubernetes Deployments Ready Status"),
    ("09-pvc-bound.png", "Figure 9: Bound PersistentVolumeClaim (mysql-pvc)"),
    ("10-configmap-secret.png", "Figure 10: ConfigMap and Secret Metadata Verification"),
    ("11-frontend-menu.png", "Figure 11: Campus Eats Angular Frontend Menu Loaded from MySQL"),
    ("12-successful-order.png", "Figure 12: Demo Order Submitted and Persisted in MySQL"),
    ("13-backend-health.png", "Figure 13: Spring Boot /health Endpoint Response"),
    ("14-actuator-prometheus.png", "Figure 14: Spring Boot /actuator/prometheus Metrics & Histograms"),
    ("15-prometheus-target-up.png", "Figure 15: Prometheus Targets Showing food-ordering-spring UP"),
    ("16-promql-request-rate.png", "Figure 16: PromQL Query 1 — HTTP Request Rate"),
    ("17-promql-p95-latency.png", "Figure 17: PromQL Query 2 — 95th Percentile Response Latency"),
    ("18-promql-5xx-errors.png", "Figure 18: PromQL Query 3 — HTTP 5xx Error Rate"),
    ("19-grafana-datasource.png", "Figure 19: Grafana Prometheus Data Source Configuration"),
    ("20-grafana-dashboard.png", "Figure 20: Grafana Dashboard — Food Ordering Application Performance"),
    ("21-grafana-alert-rule.png", "Figure 21: Grafana Alert Rule — High Backend P95 Response Latency (Normal)"),
    ("22-alert-pending.png", "Figure 22: Alert Evaluation During Controlled Latency Test (Pending State)"),
    ("23-alert-firing.png", "Figure 23: Alert Transitioned to Firing After 2 Consecutive Minutes"),
    ("23b-alert-recovered.png", "Figure 24: Alert Recovered Back to Normal After Traffic Restoration"),
    ("24-github-final-push.png", "Figure 25: Git Remotes, Commit History, and Clean Working Tree"),
    ("25-github-pull-request.png", "Figure 26: Open GitHub Pull Request to atindeRR/SSED-ESE-Set-B"),
]


def build_sections(student_name: str, roll_number: str, pr_url: str):
    fork_url = "https://github.com/KRISH2104NA/SSED-ESE-Set-B"
    upstream_url = "https://github.com/atindeRR/SSED-ESE-Set-B"
    fe_hub = "https://hub.docker.com/r/krishnav2104/food-ordering-frontend"
    be_hub = "https://hub.docker.com/r/krishnav2104/food-ordering-backend"

    return {
        "meta": {
            "title": "SSED End Semester Examination (AI316B) — Set B Practical Report",
            "subtitle": "Containerization, Kubernetes Deployment, Prometheus Monitoring, Grafana Dashboarding, and Latency Alerting for an Online Food Ordering System",
            "student_name": student_name,
            "roll_number": roll_number,
            "date": datetime.now().strftime("%d %B %Y"),
            "fork_url": fork_url,
            "upstream_url": upstream_url,
            "pr_url": pr_url,
            "fe_hub": fe_hub,
            "be_hub": be_hub,
        },
        "sections": [
            (
                "1. Aim",
                "To containerize the Online Food Ordering full-stack application (Angular frontend, Java 17 Spring Boot backend, and MySQL 8.0 database) using multi-stage Dockerfiles, deploy and verify it on Kubernetes with persistent storage, ConfigMaps, Secrets, resource limits, and health probes (Question 1), and implement end-to-end observability using Spring Boot Actuator, Micrometer Prometheus histograms, PromQL analysis, a Grafana performance dashboard, and a Grafana-managed P95 latency alert rule (Question 2)."
            ),
            (
                "2. Software Requirements & Environment",
                "• Operating System: Windows 11 with WSL2 (Ubuntu)\n"
                "• Containerization: Docker Engine / Docker Desktop (v29.x) & Docker Hub (krishnav2104)\n"
                "• Kubernetes Cluster: kind-ssed-lab (Kubernetes v1.32.2, local-path-provisioner default StorageClass 'standard')\n"
                "• CLI Tools: kubectl v1.36.1 / v1.38.0, Git 2.55.0, Node.js v22.17.0, npm 10.9.2, Python 3.11\n"
                "• Application Stack: Angular 18, Nginx 1.27 Alpine, Spring Boot 3.3.5 (Java 17), MySQL 8.0\n"
                "• Observability Stack: Spring Boot Actuator, Micrometer Prometheus Registry, Prometheus v2.55.1, kube-state-metrics v2.13.0, Grafana v11.3.0"
            ),
            (
                "3. System Architecture",
                "Browser requests reach the Angular + Nginx frontend Service (`frontend` NodePort `30081`, forwarded locally to `http://localhost:8088`). Nginx serves static Angular assets and proxies `/api/`, `/health`, and `/actuator/` over Kubernetes Service DNS to `http://backend:8080` (`backend` ClusterIP Service). The Spring Boot backend connects over Service DNS `mysql:3306` to the `mysql` ClusterIP Service backed by a `1Gi` `ReadWriteOnce` PersistentVolumeClaim (`mysql-pvc`).\n\n"
                "In the `monitoring` namespace, Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 10 seconds and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` every 15 seconds. Grafana connects to `http://prometheus.monitoring.svc.cluster.local:9090` to render the 'Food Ordering Application Performance' dashboard and evaluate the 'High Backend P95 Response Latency' alert rule every 30 seconds."
            ),
            (
                "4. Question 1 — Docker Containerization & Kubernetes Deployment (50 Marks)",
                "4.1 Multi-Stage Docker Builds:\n"
                "• Backend (`backend/Dockerfile`): Stage 1 uses `maven:3.9.9-eclipse-temurin-17-alpine` to resolve dependencies offline and package the Spring Boot fat JAR; Stage 2 runs on `eclipse-temurin:17-jre-alpine` as a non-root user (`appuser`) with container-aware JVM memory settings (`-XX:MaxRAMPercentage=75.0`).\n"
                "• Frontend (`frontend/Dockerfile`): Stage 1 uses `node:20-alpine` to build the Angular 18 production bundle (`dist/food-ui/browser`); Stage 2 uses `nginx:1.27-alpine` with `frontend/nginx.conf` reverse-proxying `/api/`, `/health`, and `/actuator/` to `http://backend:8080`.\n"
                "• Registry Images:\n"
                "  - Frontend: `krishnav2104/food-ordering-frontend:v1` (21.03 MB compressed) — " + fe_hub + "\n"
                "  - Backend: `krishnav2104/food-ordering-backend:v1` (122.69 MB compressed) — " + be_hub + "\n\n"
                "4.2 Application Enhancements & MySQL Persistence:\n"
                "• `MenuController.java` initializes `menu_items` (5 items) and `orders` tables in MySQL via `JdbcTemplate`, implements both `GET /api/orders` and `POST /api/orders`, checks MySQL connectivity (`SELECT 1`) in `/health`, and supports controlled `?delayMs=` and `/api/error-test` parameters for Question 2 testing.\n"
                "• `application.properties` configures MySQL 8 JDBC connectivity (`useSSL=false&allowPublicKeyRetrieval=true`) via environment variables and enables Micrometer histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).\n\n"
                "4.3 Kubernetes Manifests (`k8s/`):\n"
                "• Namespace `food-ordering` (`00-namespace.yaml`) isolates all Set B resources while preserving existing Set A workloads in `default`.\n"
                "• ConfigMap `food-ordering-config` (`01-configmap.yaml`) stores non-sensitive parameters (`MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL`).\n"
                "• Secret `food-ordering-secret` (`02-secret.yaml` template + `scripts/generate-k8s-secret.ps1`) generates random credentials locally without committing secrets to Git.\n"
                "• PVC `mysql-pvc` (`03-database-pvc.yaml`) provisions 1Gi `ReadWriteOnce` storage on `standard` StorageClass (`Bound`).\n"
                "• Deployments & Services (`04-database.yaml`, `05-backend.yaml`, `06-frontend.yaml`, `07-ingress.yaml`) configure `initContainers` (`wait-for-mysql`), CPU/memory requests and limits, and `/health` readiness and liveness probes.\n\n"
                "4.4 Verified Application Endpoints (`http://localhost:8088`):\n"
                "• `GET /` -> `200 OK` (Campus Eats Angular UI)\n"
                "• `GET /health` -> `{\"status\":\"ok\",\"database\":\"connected\"}`\n"
                "• `GET /api/menu` -> 5 menu items from MySQL\n"
                "• `POST /api/orders` -> `201 Created` (`\"storage\":\"mysql\"`, `orderId: \"FOOD-...\"`)\n"
                "• `GET /api/orders` -> Persisted orders retrieved from MySQL"
            ),
            (
                "5. Question 2 — Monitoring, Dashboarding & Alerting (50 Marks)",
                "5.1 Prometheus & Application Metrics:\n"
                "• Prometheus (`prom/prometheus:v2.55.1`) and `kube-state-metrics` (`v2.13.0`) were deployed in the `monitoring` namespace.\n"
                "• All three scrape targets (`food-ordering-spring`, `kube-state-metrics`, `prometheus`) were verified `UP`.\n\n"
                "5.2 PromQL Queries & Observed Results:\n"
                "• Query 1 — HTTP Request Rate:\n"
                "  `sum(rate(http_server_requests_seconds_count[5m]))`\n"
                "  Aggregates the per-second rate of completed HTTP requests across all endpoints and Pods.\n"
                "  Observed value during controlled load: `0.6256 req/s`.\n\n"
                "• Query 2 — 95th Percentile HTTP Response Latency:\n"
                "  `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`\n"
                "  Interpolates the 95th percentile request duration across cumulative `le` histogram buckets.\n"
                "  Observed value under normal traffic: `0.0288 s` (~28.8 ms).\n\n"
                "• Query 3 — HTTP 5xx Error Rate:\n"
                "  `sum(rate(http_server_requests_seconds_count{status=~\"5..\"}[5m]))`\n"
                "  Filters server-side 5xx errors and computes per-second error rate.\n"
                "  Observed value during controlled `/api/error-test` run (15 HTTP 500s): `0.0338 req/s`.\n\n"
                "• Panel 4 — Backend Pod Readiness (`kube-state-metrics`):\n"
                "  `kube_pod_status_ready{namespace=\"food-ordering\", pod=~\"backend-.*\", condition=\"true\"}`\n"
                "  Observed value: `1` (`backend-7fc49986f9-rcdqs` Ready).\n\n"
                "5.3 Grafana Dashboard (`Food Ordering Application Performance`):\n"
                "• Connected to Prometheus via `http://prometheus.monitoring.svc.cluster.local:9090` (`200 OK`).\n"
                "• Configured 4 Time Series panels with units (`reqps`, `s`, `short`), thresholds, table legends, and `10s` auto-refresh; exported to `grafana/food-ordering-dashboard.json`.\n\n"
                "5.4 Alert Rule & Controlled Latency Demonstration (`High Backend P95 Response Latency`):\n"
                "• Configuration: P95 latency (`2m` rate window) `> 1s` AND request rate `>= 0.1 req/s` (minimum traffic guard preventing false alerts on idle/NaN periods), `replaceNN(0)` reducers, `noDataState: OK`, `execErrState: Error`, evaluation interval `30s`, pending period `for: 2m`.\n"
                "• Lifecycle Verified:\n"
                "  1. Normal (`inactive`) before slow traffic (`P95 = 0.013 s`).\n"
                "  2. Controlled slow traffic (`/api/menu?delayMs=1600`) pushed P95 to `1.64–1.76 s`; alert entered `pending` at `09:09:10Z` (`14:39:10 IST`).\n"
                "  3. After persisting for 2 consecutive minutes, alert transitioned to `firing` at `09:11:10Z` (`14:41:20 IST`).\n"
                "  4. Normal fast traffic was restored and the alert recovered cleanly back to `inactive` (`Normal`) at `09:14:40Z` (`14:44:40 IST`)."
            ),
            (
                "6. Conclusion & Submission Links",
                "Both Question 1 and Question 2 of the SSED ESE Set B practical examination were implemented, deployed, verified end-to-end on Kubernetes (`kind-ssed-lab`), and documented with genuine live evidence.\n\n"
                f"• Forked GitHub Repository: {fork_url}\n"
                f"• Upstream Repository: {upstream_url}\n"
                f"• Pull Request URL: {pr_url}\n"
                f"• Docker Hub Frontend Image: {fe_hub}\n"
                f"• Docker Hub Backend Image: {be_hub}"
            ),
        ],
    }


def generate_docx(data, out_path: str):
    doc = Document()
    style = doc.styles["Normal"]
    style.font.name = "Calibri"
    style.font.size = Pt(11)

    # Cover Page
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(72)
    run = p.add_run("SSED END SEMESTER EXAMINATION (AI316B)\nSET B — PRACTICAL LAB REPORT")
    run.bold = True
    run.font.size = Pt(20)
    run.font.color.rgb = RGBColor(0x9A, 0x34, 0x12)

    p2 = doc.add_paragraph()
    p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p2.paragraph_format.space_before = Pt(18)
    r2 = p2.add_run(data["meta"]["subtitle"])
    r2.font.size = Pt(13)

    meta_table = doc.add_table(rows=6, cols=2)
    meta_table.style = "Table Grid"
    rows = [
        ("Student Name", data["meta"]["student_name"]),
        ("University Roll Number", data["meta"]["roll_number"]),
        ("Course / Paper", "Software Systems Engineering & DevOps (AI316B) — Set B"),
        ("Date", data["meta"]["date"]),
        ("GitHub Fork URL", data["meta"]["fork_url"]),
        ("GitHub Pull Request URL", data["meta"]["pr_url"]),
    ]
    for i, (k, v) in enumerate(rows):
        meta_table.rows[i].cells[0].text = k
        meta_table.rows[i].cells[1].text = v

    doc.add_page_break()

    for heading, body in data["sections"]:
        h = doc.add_heading(heading, level=1)
        h.runs[0].font.color.rgb = RGBColor(0x9A, 0x34, 0x12)
        for para in body.split("\n\n"):
            doc.add_paragraph(para)

    doc.add_page_break()
    h_ev = doc.add_heading("7. Practical Evidence & Screenshots", level=1)
    h_ev.runs[0].font.color.rgb = RGBColor(0x9A, 0x34, 0x12)

    for fname, caption in SCREENSHOT_CAPTIONS:
        img_path = os.path.join("screenshots", fname)
        if os.path.exists(img_path):
            cap_p = doc.add_paragraph()
            cap_r = cap_p.add_run(caption)
            cap_r.bold = True
            cap_r.font.size = Pt(10)
            doc.add_picture(img_path, width=Inches(6.1))
            doc.add_paragraph("")

    doc.save(out_path)
    print(f"Generated {out_path}")


def generate_pdf(data, out_path: str):
    pdf = SimpleDocTemplate(
        out_path,
        pagesize=A4,
        leftMargin=0.7 * inch,
        rightMargin=0.7 * inch,
        topMargin=0.7 * inch,
        bottomMargin=0.7 * inch,
    )
    styles = getSampleStyleSheet()
    title_style = ParagraphStyle(
        "CoverTitle",
        parent=styles["Title"],
        fontSize=20,
        leading=25,
        textColor=colors.HexColor("#9A3412"),
        alignment=1,
        spaceAfter=14,
    )
    sub_style = ParagraphStyle(
        "CoverSub",
        parent=styles["Normal"],
        fontSize=12,
        leading=17,
        alignment=1,
        spaceAfter=24,
    )
    h1_style = ParagraphStyle(
        "SectionH1",
        parent=styles["Heading1"],
        fontSize=14,
        leading=18,
        textColor=colors.HexColor("#9A3412"),
        spaceBefore=12,
        spaceAfter=6,
    )
    body_style = ParagraphStyle(
        "Body",
        parent=styles["Normal"],
        fontSize=10,
        leading=14,
        spaceAfter=6,
    )
    cap_style = ParagraphStyle(
        "Caption",
        parent=styles["Normal"],
        fontSize=9.5,
        leading=12,
        textColor=colors.HexColor("#1E293B"),
        spaceBefore=8,
        spaceAfter=4,
    )

    story = [
        Spacer(1, 1.2 * inch),
        Paragraph("SSED END SEMESTER EXAMINATION (AI316B)<br/>SET B — PRACTICAL LAB REPORT", title_style),
        Paragraph(data["meta"]["subtitle"], sub_style),
        Spacer(1, 0.3 * inch),
    ]

    table_data = [
        ["Student Name", data["meta"]["student_name"]],
        ["University Roll Number", data["meta"]["roll_number"]],
        ["Course / Paper", "SSED (AI316B) — Set B"],
        ["Date", data["meta"]["date"]],
        ["GitHub Fork", data["meta"]["fork_url"]],
        ["Pull Request", data["meta"]["pr_url"]],
        ["Frontend Docker Hub", data["meta"]["fe_hub"]],
        ["Backend Docker Hub", data["meta"]["be_hub"]],
    ]
    tbl = Table(table_data, colWidths=[1.8 * inch, 4.7 * inch])
    tbl.setStyle(
        TableStyle(
            [
                ("GRID", (0, 0), (-1, -1), 0.6, colors.HexColor("#CBD5E1")),
                ("BACKGROUND", (0, 0), (0, -1), colors.HexColor("#FFF7ED")),
                ("FONTNAME", (0, 0), (0, -1), "Helvetica-Bold"),
                ("FONTSIZE", (0, 0), (-1, -1), 9.5),
                ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
                ("PADDING", (0, 0), (-1, -1), 6),
            ]
        )
    )
    story.append(tbl)
    story.append(PageBreak())

    for heading, body in data["sections"]:
        story.append(Paragraph(heading, h1_style))
        for para in body.split("\n\n"):
            safe = para.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br/>")
            story.append(Paragraph(safe, body_style))

    story.append(PageBreak())
    story.append(Paragraph("7. Practical Evidence & Screenshots", h1_style))
    max_w = 6.5 * inch
    max_h = 4.2 * inch

    for fname, caption in SCREENSHOT_CAPTIONS:
        img_path = os.path.join("screenshots", fname)
        if os.path.exists(img_path):
            with PILImage.open(img_path) as im:
                iw, ih = im.size
            scale = min(max_w / iw, max_h / ih)
            story.append(Paragraph(f"<b>{caption}</b>", cap_style))
            story.append(RLImage(img_path, width=iw * scale, height=ih * scale))
            story.append(Spacer(1, 0.12 * inch))

    pdf.build(story)
    print(f"Generated {out_path}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--name", required=True)
    parser.add_argument("--roll", required=True)
    parser.add_argument("--pr-url", required=True)
    args = parser.parse_args()

    data = build_sections(args.name, args.roll, args.pr_url)
    generate_docx(data, "SSED_ESE_Set_B_Report.docx")
    generate_pdf(data, "SSED_ESE_Set_B_Report.pdf")


if __name__ == "__main__":
    main()
