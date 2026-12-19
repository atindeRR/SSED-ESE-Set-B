#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
source reports/ports
exec > >(tee reports/summary.txt) 2>&1
local_cluster
pass=0 fail=0 skip=0
check(){
 local label=$1
 shift
 if "$@" >/dev/null; then echo "PASS $label"; pass=$((pass+1)); else echo "FAIL $label"; fail=$((fail+1)); fi
}
k get nodes >reports/nodes.txt
k get all,pvc,cm >reports/resources.txt
k get secrets -o name >reports/secrets.txt
k get deploy -o json |jq '[.items[].spec.template.spec.containers[]|{name,image,resources,livenessProbe,readinessProbe}]' >reports/limits.json
k get pods -o json >reports/pods.json
check ready jq -e '(.items|length)==5 and all(.items[];.status.phase=="Running" and .status.containerStatuses[0].ready and .status.containerStatuses[0].restartCount==0)' reports/pods.json
check storage grep -E 'mysql +Bound' reports/resources.txt
check nodeport grep -E 'frontend +NodePort' reports/resources.txt
check config k get cm food
check credentials k get secret food-auth -o name
check limits jq -e 'all(.[]; .resources.requests.cpu and .resources.limits.memory)' reports/limits.json
check probes jq -e 'any(.[];.name=="backend" and .livenessProbe.httpGet.path=="/health" and .readinessProbe.httpGet.path=="/health")' reports/limits.json
fetch(){ curl -fsS --max-time 12 "$2" "${@:4}" -o reports/"$1".json && jq -e "$3" reports/"$1".json; }
check angular curl -fsS "$frontend/" -o reports/index.html
check root grep app-root reports/index.html
check windows curl.exe -fsS "$frontend/api/menu" -o reports/windows-menu.json
check health fetch health "$backend/health" '.status=="ok"'
check jdbc fetch actuator "$backend/actuator/health" '.status=="UP"'
check menu fetch menu "$frontend/api/menu" '.[0].name=="Margherita Pizza"'
check order fetch order "$frontend/api/orders" '.orderId|test("^FOOD-[0-9]+$")' -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}'
check mysql k exec deploy/mysql -- sh -ec 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h127.0.0.1 -u"$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT 1"'
# One intentional invalid order exercises the controller's null handling.
curl -sS "$frontend/api/orders" -H 'Content-Type: application/json' -d '{"items":null}' -o reports/negative.json -w 'Negative test HTTP %{http_code}\n'
check metrics curl -fsS "$backend/actuator/prometheus" -o reports/metrics.txt
for suffix in count bucket; do check "$suffix" grep "^http_server_requests_seconds_$suffix" reports/metrics.txt; done
scripts/generate-traffic.sh 40
check prometheus curl -fsS "$prometheus/-/ready"
check target fetch targets "$prometheus/api/v1/targets" '.data.activeTargets[0].health=="up"'
for i in 0 1 2 3; do
 check "query$i" fetch "query$i" "$prometheus/api/v1/query" '.status=="success" and (.data.result[0].value[1]|tonumber|isfinite)' -G --data-urlencode "query=$(jq -r ".[$i]" prometheus/queries.json)"
done
auth=$(k get secret food-auth -o jsonpath='{.data.GF_SECURITY_ADMIN_PASSWORD}'|base64 -d)
gf(){ fetch "$1" "$grafana/api/$2" "$3" -K - <<<"user = admin:$auth"; }
check datasource gf source datasources/uid/foodprom/health '.status=="OK"'
check dashboard gf dashboard dashboards/uid/food '.dashboard.title=="Food Ordering Application Performance" and (.dashboard.panels|length)==4'
check rule gf rule v1/provisioning/alert-rules/foodslow '.for=="2m" and .data[1].model.conditions[0].evaluator.params[0]==1'
check evaluation gf evaluation prometheus/grafana/api/v1/rules 'any(.data.groups[].rules[];.health=="ok" and (.name|contains("Food API")))'
for item in ci fork; do
 if [[ -f reports/$item.json ]]; then check "$item" jq -e '.fork==true or .conclusion=="success"' reports/$item.json; else echo "SKIP $item"; skip=$((skip+1)); fi
done
echo "PASS $pass FAIL $fail SKIP $skip"
exit "$fail"
