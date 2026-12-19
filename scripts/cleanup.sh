#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
local_cluster
read -rp 'Type REMOVE FOOD to remove assignment workloads and retain data and credentials: ' answer
[[ $answer == 'REMOVE FOOD' ]] || exit 1
scripts/stop-port-forward.sh
for f in k8s/0[4-8]*yaml; do
 if [[ -s $f ]]; then k delete --ignore-not-found -f "$f"; fi
done
k delete configmap food source provider dashboard alerts prometheus --ignore-not-found
