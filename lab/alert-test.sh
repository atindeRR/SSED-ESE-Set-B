source lab/env.sh
url=http://127.0.0.1:18080/api/menu
curl -fsS "$url"
echo
trap 'k exec deploy/backend -- unlink /tmp/setb-delay' EXIT
k exec deploy/backend -- touch /tmp/setb-delay
for i in {1..110}; do
  curl -fsS --max-time 10 -o /dev/null -w '%{http_code} %{time_total}s\n' "$url"
  sleep 0.5
done
