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
