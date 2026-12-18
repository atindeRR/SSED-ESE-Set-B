#!/usr/bin/env bash
# Executable acceptance checks for Q1 + Q2. Exits non-zero on the first failure.
# Every "all X are ready" check first asserts the set is non-empty and of the expected size.
# Usage: scripts/verify.sh [APP_URL]   (default http://localhost:30080, the kind NodePort mapping)
set -uo pipefail
NS=food-ordering
APP=${1:-http://localhost:30080}
PROM_LOCAL=19090
pass=0
ok()   { echo "PASS  $*"; pass=$((pass+1)); }
fail() { echo "FAIL  $*"; exit 1; }
need() { command -v "$1" >/dev/null || fail "missing tool: $1"; }
need kubectl; need curl; need python3

echo "== Q1: Kubernetes objects in namespace $NS"
kubectl get ns "$NS" >/dev/null 2>&1 && ok "namespace $NS exists" || fail "namespace $NS missing"

for d in mysql backend frontend; do
  want=$(kubectl -n $NS get deploy $d -o jsonpath='{.spec.replicas}' 2>/dev/null)
  [ -n "$want" ] && [ "$want" -ge 1 ] || fail "deployment $d missing or 0 replicas"
  ready=$(kubectl -n $NS get deploy $d -o jsonpath='{.status.readyReplicas}')
  [ "${ready:-0}" = "$want" ] && ok "deployment $d ready $ready/$want" || fail "deployment $d ready ${ready:-0}/$want"
done

npods=$(kubectl -n $NS get pods --no-headers 2>/dev/null | grep -c .)
[ "$npods" -ge 3 ] || fail "expected >=3 pods, found $npods"
notready=$(kubectl -n $NS get pods -o jsonpath='{range .items[*]}{.metadata.name}={.status.containerStatuses[0].ready}{"\n"}{end}' | grep -v '=true$' || true)
[ -z "$notready" ] && ok "$npods pods, all Ready" || fail "pods not ready: $notready"

for s in mysql:ClusterIP backend:ClusterIP frontend:NodePort; do
  t=$(kubectl -n $NS get svc ${s%%:*} -o jsonpath='{.spec.type}' 2>/dev/null)
  [ "$t" = "${s##*:}" ] && ok "service ${s%%:*} type $t" || fail "service ${s%%:*} type '${t}' (want ${s##*:})"
done

kubectl -n $NS get configmap food-config >/dev/null 2>&1 && ok "configmap food-config" || fail "configmap missing"
kubectl -n $NS get secret mysql-secret >/dev/null 2>&1 && ok "secret mysql-secret" || fail "secret missing"
phase=$(kubectl -n $NS get pvc mysql-data -o jsonpath='{.status.phase}' 2>/dev/null)
[ "$phase" = Bound ] && ok "pvc mysql-data Bound" || fail "pvc mysql-data phase '$phase'"

res=$(kubectl -n $NS get deploy backend -o jsonpath='{.spec.template.spec.containers[0].resources.requests.cpu},{.spec.template.spec.containers[0].resources.limits.memory}')
[[ "$res" =~ ^[^,]+,[^,]+$ ]] && ok "backend requests/limits set ($res)" || fail "backend resources missing"
res=$(kubectl -n $NS get deploy frontend -o jsonpath='{.spec.template.spec.containers[0].resources.requests.cpu},{.spec.template.spec.containers[0].resources.limits.memory}')
[[ "$res" =~ ^[^,]+,[^,]+$ ]] && ok "frontend requests/limits set ($res)" || fail "frontend resources missing"
for p in livenessProbe readinessProbe; do
  path=$(kubectl -n $NS get deploy backend -o jsonpath="{.spec.template.spec.containers[0].$p.httpGet.path}")
  [ "$path" = /health ] && ok "backend $p on /health" || fail "backend $p path '$path'"
done

echo "== Q1: application through the frontend ($APP)"
menu=$(curl -fsS --max-time 10 "$APP/api/menu") || fail "GET $APP/api/menu failed"
n=$(python3 -c 'import json,sys;print(len(json.loads(sys.argv[1])))' "$menu")
[ "$n" -ge 1 ] && ok "menu returned $n items" || fail "menu empty"
order=$(curl -fsS --max-time 10 -X POST "$APP/api/orders" -H 'content-type: application/json' -d '{"items":[{"id":1}]}') || fail "POST order failed"
echo "$order" | grep -q '"orderId":"FOOD-' && ok "demo order accepted: $order" || fail "unexpected order response: $order"
curl -fsS --max-time 10 "$APP/" | grep -q '<app-root' && ok "frontend serves Angular index" || fail "frontend index missing"
db=$(curl -sS --max-time 15 "$APP/api/db-check")
echo "$db" | grep -q '"database":"UP"' && ok "backend reaches MySQL via Service DNS: $db" || fail "db-check: $db"

echo "== Q2: metrics"
metrics=$(curl -fsS --max-time 10 "$APP/actuator/prometheus") || fail "/actuator/prometheus unreachable"
echo "$metrics" | grep -q '^http_server_requests_seconds_count' && ok "http_server_requests_seconds_count exposed" || fail "count metric missing"
echo "$metrics" | grep -q '^http_server_requests_seconds_bucket' && ok "http_server_requests_seconds_bucket exposed (histogram on)" || fail "bucket metric missing"

if kubectl get ns monitoring >/dev/null 2>&1; then
  kubectl -n monitoring port-forward svc/monitoring-kube-prometheus-prometheus $PROM_LOCAL:9090 >/dev/null 2>&1 &
  pf=$!; trap 'kill $pf 2>/dev/null' EXIT; sleep 3
  q() { curl -fsS --max-time 10 "http://localhost:$PROM_LOCAL/api/v1/query" --data-urlencode "query=$1"; }
  t=$(curl -fsS "http://localhost:$PROM_LOCAL/api/v1/targets?state=active") || fail "prometheus API unreachable"
  up=$(python3 -c 'import json,sys;ts=[x for x in json.loads(sys.argv[1])["data"]["activeTargets"] if x["labels"].get("namespace")=="food-ordering"];print(len(ts),sum(x["health"]=="up" for x in ts))' "$t")
  set -- $up
  [ "$1" -ge 1 ] && [ "$1" = "$2" ] && ok "prometheus targets in food-ordering: $2/$1 UP" || fail "food-ordering targets UP: ${2:-0}/${1:-0}"
  for expr in 'sum(rate(http_server_requests_seconds_count[5m]))' \
              'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))' \
              'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)' \
              'sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})'; do
    r=$(q "$expr") || fail "query failed: $expr"
    v=$(python3 -c 'import json,sys;r=json.loads(sys.argv[1])["data"]["result"];print(r[0]["value"][1] if r else "EMPTY")' "$r")
    [ "$v" != EMPTY ] && ok "PromQL non-empty ($v): $expr" || fail "PromQL empty (generate traffic first): $expr"
  done
else
  echo "SKIP  monitoring namespace not present yet"
fi
echo "== ALL $pass CHECKS PASSED"
