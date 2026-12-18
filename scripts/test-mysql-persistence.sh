#!/usr/bin/env bash
set -euo pipefail
NAMESPACE="${NAMESPACE:-food-ordering}"
POD="$(kubectl get pod -n "$NAMESPACE" -l app=mysql -o jsonpath='{.items[0].metadata.name}')"

mysql_query() {
  local pod_name="$1"
  local sql="$2"
  kubectl exec -n "$NAMESPACE" "$pod_name" -- sh -c \
    'MYSQL_PWD="$MYSQL_PASSWORD" mysql --user="$MYSQL_USER" "$MYSQL_DATABASE" -Nse "$1"' sh "$sql"
}

mysql_query "$POD" 'CREATE TABLE IF NOT EXISTS persistence_smoke (id INT PRIMARY KEY); TRUNCATE TABLE persistence_smoke; INSERT INTO persistence_smoke (id) VALUES (1); SELECT COUNT(*) FROM persistence_smoke;'
echo "Created a temporary verification row in MySQL Pod $POD. Restarting only that Pod..."
kubectl delete pod -n "$NAMESPACE" "$POD" --wait=true
kubectl rollout status deployment/mysql -n "$NAMESPACE" --timeout=180s
POD="$(kubectl get pod -n "$NAMESPACE" -l app=mysql -o jsonpath='{.items[0].metadata.name}')"
COUNT="$(mysql_query "$POD" 'SELECT COUNT(*) FROM persistence_smoke;')"
if [[ "$COUNT" != "1" ]]; then
  echo "Persistence check failed: expected 1 row after restart, got $COUNT" >&2
  exit 1
fi
echo "PASS: the verification row survived the MySQL Pod restart."
mysql_query "$POD" 'DROP TABLE persistence_smoke;'
echo 'Removed the temporary verification table.'
