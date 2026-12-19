#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
mkdir -p reports
k(){ kubectl --context food-setb -n food-ordering "$@"; }
local_cluster(){
 docker inspect food-setb --format '{{.Config.Image}}'|grep -q kicbase
 k config view --minify -o jsonpath='{.clusters[0].cluster.server}'|grep -Eq '^https://(127\.0\.0\.1|localhost|192\.168\.49\.2):'
 k get node food-setb
}
apply(){
 k apply --dry-run=client -f "$1"
 k apply --dry-run=server -f "$1"
 k apply -f "$1"
}
