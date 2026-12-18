"""Append a synthetic rule only inside the disposable CI workspace."""
from pathlib import Path

path = Path("grafana/alert.yaml")
original = path.read_text()
rule = original[original.index("  - uid: campus-latency"):]
rule = rule.replace("campus-latency", "campus-simulation")
rule = rule.replace("title: HTTP", "title: SIMULATION 1.5 seconds - HTTP")
line = next(line for line in rule.splitlines() if "histogram_quantile" in line)
path.write_text(original.rstrip() + "\n" + rule.replace(line, "          vector(1.5)"))
