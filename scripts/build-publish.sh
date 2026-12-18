#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
: "${REGISTRY_PREFIX:?Set REGISTRY_PREFIX e.g. docker.io/YOUR_USER}"
TAG="${TAG:-v1}"
docker build -t "$REGISTRY_PREFIX/food-backend:$TAG" backend
docker build -t "$REGISTRY_PREFIX/food-frontend:$TAG" frontend
docker push "$REGISTRY_PREFIX/food-backend:$TAG"
docker push "$REGISTRY_PREFIX/food-frontend:$TAG"
