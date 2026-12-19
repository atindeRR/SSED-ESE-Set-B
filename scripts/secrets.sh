#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
local_cluster
if [[ -z $(k get secret food-auth --ignore-not-found -o name) ]]; then
 [[ -z $(k get pvc mysql --ignore-not-found -o name) ]] || { echo 'Restore original credentials for existing PVC'; exit 1; }
 {
 echo MYSQL_USER=food
 for key in MYSQL_PASSWORD MYSQL_ROOT_PASSWORD GF_SECURITY_ADMIN_PASSWORD; do
 echo "$key=$(openssl rand -hex 24)"
 done
 } | k create secret generic food-auth --from-env-file=/dev/stdin
fi
k get secret food-auth -o json|jq -e '.data|[.MYSQL_USER,.MYSQL_PASSWORD,.MYSQL_ROOT_PASSWORD,.GF_SECURITY_ADMIN_PASSWORD]|all(length>0)'
