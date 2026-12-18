import os, glob, datetime
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, Image, Preformatted
from reportlab.lib.units import inch

OUT_PDF = "2500291539009_Sharad_Verma_SETB.pdf"
PR_URL = "https://github.com/atindeRR/SSED-ESE-Set-B/pull/179"
FORK_URL = "https://github.com/vsharad371-creator/SSED-ESE-Set-B"
SCREENSHOTS = sorted(glob.glob("screenshots\\*.png") + glob.glob("screenshots\\*.jpg") + glob.glob("*.png") + glob.glob("*.jpg"))

styles = getSampleStyleSheet()
title_s = ParagraphStyle("TitleS", parent=styles["Title"], fontSize=16.5, textColor=colors.HexColor("#1F2937"))
h2_s = ParagraphStyle("H2S", parent=styles["Heading2"], fontSize=12.5, textColor=colors.HexColor("#9A3412"), spaceBefore=12, spaceAfter=4)
body_s = ParagraphStyle("BodyS", parent=styles["BodyText"], fontSize=10, leading=14)
code_s = ParagraphStyle("CodeS", parent=styles["Code"], fontSize=7.8, leading=9.8, backColor=colors.HexColor("#F3F4F6"))

doc = SimpleDocTemplate(OUT_PDF, pagesize=A4, leftMargin=36, rightMargin=36, topMargin=36, bottomMargin=36)
story = []
story.append(Paragraph("SSED ESE (Set-B) — Campus Eats Kubernetes &amp; Monitoring Submission", title_s))
story.append(Paragraph("Student: Sharad Verma ^| Roll No: 2500291539009 ^| Section: B ^| Namespace: food-ordering", body_s))
story.append(Paragraph("Pull Request: &lt;a href='" + PR_URL + "' color='blue'&gt;" + PR_URL + "&lt;/a&gt; (#179)", body_s))
story.append(Paragraph("Repository: &lt;a href='" + FORK_URL + "' color='blue'&gt;" + FORK_URL + "&lt;/a&gt; ^| Generated: " + datetime.datetime.now().strftime("%%Y-%%m-%%d %%H:%%M"), body_s))
story.append(Spacer(1, 10))

rows = [
    ["Component / Item", "Details / Status"],
    ["Pull Request (#179)", PR_URL + " (Open)"],
    ["Frontend (Angular + Nginx)", "sharad9068/food-ordering-frontend:v3 (:latest) | NodePort 30080 | 1/1 Running"],
    ["Backend (Spring Boot + Java 17)", "sharad9068/food-ordering-backend:v1 (:latest) | ClusterIP 8080 | 1Gi limit | 1/1 Running"],
    ["Database (MySQL 8.0)", "mysql:8.0 | ClusterIP 3306 | PVC mysql-pvc | 1/1 Running"],
    ["Prometheus", "prom/prometheus:latest | NodePort 30090 | Scrape: backend-service:8080/actuator/prometheus (1/1 up)"],
    ["Grafana", "grafana/grafana:latest | NodePort 30300 | Datasource: http://prometheus-service:9090"],
]
tbl = Table(rows, colWidths=[2.1*inch, 5.1*inch])
tbl.setStyle(TableStyle([
    ("BACKGROUND", (0,0), (-1,0), colors.HexColor("#1F2937")),
    ("TEXTCOLOR", (0,0), (-1,0), colors.white),
    ("GRID", (0,0), (-1,-1), 0.5, colors.grey),
    ("VALIGN", (0,0), (-1,-1), "TOP"),
    ("FONTSIZE", (0,0), (-1,-1), 8.8),
    ("PADDING", (0,0), (-1,-1), 5),
]))
story.append(tbl)

story.append(Paragraph("Summary of Deployment &amp; Fixes", h2_s))
story.append(Paragraph("1. Frontend Nginx &amp; Dist Path: Updated nginx.conf to proxy /api/ to backend-service.food-ordering.svc.cluster.local:8080 and copied Angular build from /app/dist/food-ui/browser/.", body_s))
story.append(Paragraph("2. Backend Memory &amp; Startup: Increased memory limit to 1Gi with JAVA_TOOL_OPTIONS (-XX:+UseSerialGC -Xmx650m -Xms256m) and probe delays to resolve OOMKills (Exit Code 137).", body_s))
story.append(Paragraph("3. Monitoring: Configured prometheus.yml to scrape /actuator/prometheus every 15s, exposed Prometheus (30090) and Grafana (30300), and verified Prometheus API datasource in Grafana.", body_s))

for fname in ["k8s_status.txt", "k8s\\05-backend.yaml", "frontend\\Dockerfile", "prometheus\\prometheus.yml"]:
    if os.path.exists(fname):
        story.append(Paragraph(fname, h2_s))
        with open(fname, "r", encoding="utf-8", errors="replace") as f:
            story.append(Preformatted(f.read(), code_s))

if SCREENSHOTS:
    story.append(Paragraph("Screenshots", h2_s))
    for img in SCREENSHOTS:
        im = Image(img)
        w, h = im.imageWidth, im.imageHeight
        scale = min(7.1*inch / max(w, 1), 4.0*inch / max(h, 1))
        im.drawWidth = w * scale
        im.drawHeight = h * scale
        story.append(Paragraph(img, body_s))
        story.append(im)
        story.append(Spacer(1, 8))

doc.build(story)
print("Generated:", os.path.abspath(OUT_PDF))
