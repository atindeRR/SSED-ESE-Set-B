#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
source reports/ports
local_cluster
pw=$(k get secret food-auth -o jsonpath='{.data.GF_SECURITY_ADMIN_PASSWORD}'|base64 -d)
api(){ curl -fsS --max-time 10 -K - "$grafana/api/$1" "${@:2}" <<<"user = admin:$pw"; }
base=v1/provisioning/alert-rules
api "$base/foodslow" > reports/original.json
jq 'del(.id,.updated,.provenance,.orgID)|.uid="foodsim"|.title="SIMULATION - 2 second latency"|.data[0].model.expr="vector(2)"|.annotations.summary="Synthetic evaluation only"' reports/original.json >reports/simulation.json
api "$base" -H 'Content-Type: application/json' -d @reports/simulation.json >/dev/null
trap 'api "$base/foodsim" -X DELETE' EXIT
for i in {1..23}; do
 sleep 10
 api prometheus/grafana/api/v1/rules |jq '.data.groups[].rules[]|select(.name|startswith("SIMULATION"))' >reports/demo-$i.json
 state=$(jq -r .state reports/demo-$i.json)
 echo "$i $state"
 if [[ $state == firing ]]; then exit 0; fi
done
exit 1
