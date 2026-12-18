source lab/env.sh
pids=()
trap 'kill "${pids[@]}" 2>/dev/null || true' EXIT
ports=(frontend:18080:80 backend:18081:8080)
if [[ ${1:-all} != app ]]; then ports+=(prometheus:19090:9090 grafana:13000:3000); fi
for spec in "${ports[@]}"; do
  kubectl --context kind-setb -n food-ordering port-forward "svc/${spec%%:*}" "${spec#*:}" &
  pids+=($!)
done
wait -n
