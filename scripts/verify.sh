#!/usr/bin/env bash
# Run on a disposable cluster with both images already loaded.
set -euo pipefail
mkdir -p evidence .runtime
bash scripts/secrets.sh
k() { kubectl -n food-ordering "$@"; }
ready() { k rollout status deployment/"$1" --timeout=210s; }
forward() {
  k port-forward "service/$1" "$2" >".runtime/$1.log" 2>&1 &
  pids+=("$!")
}
pids=()
test_profile=false
cleanup() {
  if [[ "$test_profile" == true ]]; then k set env deployment/backend SPRING_PROFILES_ACTIVE- || true; fi
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
}
trap cleanup EXIT
kubectl apply -k k8s
kubectl apply -k .
ready mysql
ready backend
ready frontend
forward frontend 8082:80
forward backend 8080:8080
curl --retry 15 --retry-connrefused --retry-delay 2 -fsS http://127.0.0.1:8082/api/menu
python scripts/evidence.py app
{
  previous=$(k get pvc mysql-data -o jsonpath='{.spec.volumeName}')
  echo "MySQL before replacement"
  k get pod -l app=mysql
  k get pvc
  k rollout restart deployment/mysql
  ready mysql
  [[ -n "$previous" && "$previous" == "$(k get pvc mysql-data -o jsonpath='{.spec.volumeName}')" ]]
  echo "MySQL after replacement"
  k get pod -l app=mysql
  k get pvc
  curl -fsS --retry 10 --retry-all-errors --retry-delay 2 "http://127.0.0.1:8082/api/orders/$(cat .runtime/order)" | python -m json.tool
} | tee evidence/persistence.txt
grep -Fq "$(cat .runtime/order)" evidence/persistence.txt
ready prometheus
ready kube-state-metrics
ready grafana
{
  k get pods
  k get svc
  k get pvc
  k get configmap food-settings
  k get secrets -o custom-columns=NAME:.metadata.name,TYPE:.type
} | tee evidence/workloads.txt
k get pvc mysql-data -o jsonpath='{.status.phase}' | grep -q Bound
k get deployment backend -o json | python -c 'import json,sys; c=json.load(sys.stdin)["spec"]["template"]["spec"]["containers"][0]; print(json.dumps({k:c[k] for k in ["image","resources","readinessProbe","livenessProbe"]},indent=2))' > evidence/probes.json
forward prometheus 9090:9090
forward grafana 13000:3000
k set env deployment/backend SPRING_PROFILES_ACTIVE=monitor-test
test_profile=true
ready backend
forward backend 18080:8080
curl --retry 15 --retry-connrefused --retry-delay 2 -fsS http://127.0.0.1:18080/health
python scripts/evidence.py metrics
k set env deployment/backend SPRING_PROFILES_ACTIVE-
ready backend
test_profile=false
curl --retry 12 --retry-all-errors --retry-delay 2 -fsS http://127.0.0.1:8082/api/menu | tee evidence/final-menu.json
k get pods | tee evidence/final-pods.txt
