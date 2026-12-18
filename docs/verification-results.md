# Verification in progress

Static verification executed successfully: **5 passed, 0 failed**.

- Application Kustomization renders.
- Monitoring Kustomization renders with resolved ConfigMap references.
- PowerShell scripts parse.
- Grafana dashboard JSON parses and contains four panels.
- Prometheus configuration copies match.

See [captured static output](evidence/static-verification.txt).

Additional executed container checks:

| Check | Result | Evidence |
|---|---|---|
| Angular production and frontend image build | PASS | [Clean build output](evidence/frontend-build-verified.txt) |
| Frontend Nginx configuration | PASS | [Nginx output](evidence/frontend-nginx-test.txt) |
| MySQL image database initialization and authenticated SELECT 1 | PASS | [SQL output](evidence/mysql-image-test.txt) |

Current checkpoint: **8 passed checks** (5 static and 3 container checks). Kubernetes runtime verification has not been executed yet. The backend build and Kind node-image download are still in progress. No deployed URL, image push, alert state, persistence check, or examination submission is claimed as verified here.

The supplied frontend dependency audit reports 62 findings, including four critical build-tool findings. See [audit output](evidence/frontend-audit.json). Recommended fixes require a major framework migration, which remains unresolved.

This file will be replaced by the actual executed runtime results from scripts/verify.ps1.
