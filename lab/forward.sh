source lab/env.sh
pids=()
trap 'kill "${pids[@]}" 2>/dev/null || true' EXIT
for spec in frontend:18080:80 backend:18081:8080 prometheus:19090:9090 grafana:13000:3000; do
  k port-forward "svc/${spec%%:*}" "${spec#*:}" &
  pids+=($!)
done
wait
