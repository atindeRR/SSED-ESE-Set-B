#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
exec > >(tee reports/deploy.log) 2>&1
scripts/check-prerequisites.sh
minikube status -p food-setb || minikube start -p food-setb --driver=docker --cpus=2 --memory=3072
local_cluster
k wait --for=condition=Ready node/food-setb --timeout=180s
cached=$(minikube -p food-setb image ls)
for img in $(awk '/^ +image:/{print $2}' k8s/*.yaml); do
 if ! grep -Fqx "docker.io/${img}" <<<"$cached" && ! grep -Fqx "docker.io/library/${img}" <<<"$cached"; then
  docker image inspect "$img" >/dev/null 2>&1 || docker pull "$img"
  minikube -p food-setb image load "$img"
 fi
done
apply k8s/00-namespace.yaml
apply k8s/01-configmap.yaml
scripts/secrets.sh
apply k8s/03-database-pvc.yaml
for name in prometheus source provider dashboard alerts; do
 file=grafana/$name.yaml
 [[ $name != prometheus ]] || file=prometheus/prometheus.yml
 [[ $name != dashboard ]] || file=grafana/dashboard.json
 k create configmap "$name" --from-file="$file" --dry-run=client -o yaml | k apply -f -
done
for file in k8s/0[4-8]-*.yaml; do
 [[ -s $file ]] || continue
 name=$(awk '/^  name:/{print $2;exit}' "$file")
 apply "$file"
 k rollout status deployment/"$name" --timeout=6m
done
scripts/start-port-forward.sh
scripts/verify.sh
