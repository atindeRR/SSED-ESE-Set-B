#!/bin/sh
set -eu
k() { docker exec -i setb-k3s kubectl -n food-ordering "$@"; }
order=$(grep -oE 'FOOD-[a-f0-9-]{36}' evidence/order.json | head -1)
test -n "$order"
check() {
  k get pods,svc,pvc
  row=$(echo "SELECT id, items, created_at FROM demo_orders WHERE id='$order'" |
    k exec -i deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE"')
  echo "$row" | grep -F "$order"
}
date -u
docker images setb/backend
docker images setb/frontend
k get configmap food-config
k get secret mysql-auth
k describe deploy backend | grep -A 10 'Limits:'
check
k rollout restart deploy/mysql
k rollout status deploy/mysql --timeout=180s
check
wget -qO- http://127.0.0.1:18081/health
echo
