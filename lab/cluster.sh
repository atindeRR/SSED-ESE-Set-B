source lab/env.sh
kind version
docker info --format 'Engine {{.ServerVersion}}'
if ! kind get clusters | grep -qx setb; then
  kind create cluster --name setb --image kindest/node:v1.37.0 --kubeconfig "$KUBECONFIG" --wait 150s
else
  kind export kubeconfig --name setb --kubeconfig "$KUBECONFIG"
fi
k get nodes -o wide
k get storageclass
if ! docker network inspect kind --format '{{range .Containers}}{{println .Name}}{{end}}' | grep -qx local-registry; then
  docker network connect kind local-registry
fi
docker exec setb-control-plane mkdir -p /etc/containerd/certs.d/localhost:5000
echo '[host."http://local-registry:5000"]' | docker exec -i setb-control-plane tee /etc/containerd/certs.d/localhost:5000/hosts.toml
kind load docker-image --name setb grafana/grafana:11.2.2 prom/prometheus:v2.54.1 mysql:8.4
