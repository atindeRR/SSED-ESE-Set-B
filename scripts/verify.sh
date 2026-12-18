#!/usr/bin/env bash
# Run on a fresh, disposable Kind cluster named food.
set -euo pipefail
cd "$(dirname "$0")/.."
test "$(kubectl config current-context)" = kind-food
mkdir -p evidence
tail -n 2 evidence/images.txt > /tmp/food-current-images
cp /tmp/food-current-images evidence/images.txt
k(){ kubectl -n food-ordering "$@"; }
python3 -m venv /tmp/food-tests
source /tmp/food-tests/bin/activate
(pip -q install playwright==1.52.0 requests && python -m playwright install chromium --only-shell) >/tmp/browser-setup.log 2>&1 &
browser=$!
kind load docker-image --name food "ghcr.io/danishmbox/food-frontend:$TAG" "ghcr.io/danishmbox/food-backend:$TAG"
echo "Images built from commit $TAG" >evidence/run.txt
echo "https://github.com/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID" >>evidence/run.txt
DEMO_PROBES=true bash scripts/deploy.sh | tee evidence/cluster.txt
k get pvc mysql-data -o jsonpath='{.status.phase}' | grep -q Bound
node=$(kubectl get node food-control-plane -o jsonpath='{.status.addresses[?(@.type=="InternalIP")].address}')
curl -fsS --noproxy '*' "http://$node:30080/api/menu" | jq -e 'length==3' | tee evidence/nodeport.txt
forward(){
  k port-forward "svc/$1" "$2" >"/tmp/$1-forward.log" 2>&1 &
}
forward frontend 8080:80
forward backend 8082:8080
forward prometheus 9090:9090
forward grafana 3000:3000
for url in localhost:8080/health localhost:8082/health localhost:9090/-/ready localhost:3000/api/health; do
  curl -fsS --retry 20 --retry-connrefused --retry-delay 2 "http://$url"
done
curl -fsS http://localhost:8080/api/menu | jq -e . | tee evidence/menu.json
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}' http://localhost:8080/api/orders | jq -e . | tee evidence/order.json
id=$(jq -er .orderId evidence/order.json)
[[ "$id" =~ ^FOOD-[a-f0-9-]+$ ]]
row(){
  k exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h 127.0.0.1 -N -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT id FROM demo_orders"' | grep -Fx "$id"
}
{
  echo "Before replacement"
  old=$(k get pod -l app=mysql -o jsonpath='{.items[0].metadata.name}')
  echo "$old"
  row
  k delete pod "$old" --wait=true
  k rollout status deployment/mysql --timeout=180s
  k wait pod -l app=mysql --for=condition=Ready --timeout=180s
  new=$(k get pod -l app=mysql -o jsonpath='{.items[0].metadata.name}')
  echo "After replacement $new"
  test "$old" != "$new"
  row
  k get pvc,pods
} | tee evidence/persistence.txt
wait "$browser" || { tail -30 /tmp/browser-setup.log; exit 1; }
GF_PASSWORD=$(k get secret food-credentials -o jsonpath='{.data.GF_SECURITY_ADMIN_PASSWORD}' | base64 -d)
echo "::add-mask::$GF_PASSWORD"
export GF_PASSWORD
python -u scripts/measure.py
