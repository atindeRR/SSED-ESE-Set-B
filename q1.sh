#!/bin/sh
set -eu
k() { docker exec -i setb-k3s kubectl -n food-ordering "$@"; }
apply() { k apply -f - < "$1"; }
apply k8s/00-namespace.yaml
apply k8s/01-configmap.yaml
auth=$(k get secret mysql-auth --ignore-not-found -o name)
if [ -z "$auth" ]; then
  sed -e "s/__APP_PASSWORD__/$(cat /proc/sys/kernel/random/uuid)/" \
      -e "s/__ROOT_PASSWORD__/$(cat /proc/sys/kernel/random/uuid)/" k8s/02-secret.yaml | k create -f -
fi
apply k8s/03-database-pvc.yaml
apply k8s/04-database.yaml
for component in backend frontend; do
  image=setb/$component:1.0
  if [ "${REBUILD:-0}" = 1 ] || ! docker image inspect "$image" >/dev/null 2>&1; then
    docker build --progress=plain -t "$image" "$component"
  fi
  docker save "$image" | docker exec -i setb-k3s ctr images import -
done
k rollout status deploy/mysql --timeout=360s
apply k8s/05-backend.yaml
k rollout status deploy/backend --timeout=240s
apply k8s/06-frontend.yaml
k rollout status deploy/frontend --timeout=120s
k get pods,svc,pvc
