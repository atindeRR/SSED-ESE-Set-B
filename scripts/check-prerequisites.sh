#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
for t in docker kubectl minikube jq openssl curl python3; do command -v "$t" || exit 1; done
docker version
minikube version
kubectl version --client
df -h .
free -h
