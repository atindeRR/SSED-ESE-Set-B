#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TAG="${IMAGE_TAG:-latest}"
BACKEND_TAG="food-ordering-backend:${TAG}"
FRONTEND_TAG="food-ordering-frontend:${TAG}"
docker build -t "$BACKEND_TAG" "$ROOT/backend"
docker build -t "$FRONTEND_TAG" "$ROOT/frontend"
if [[ -n "${DOCKERHUB_USERNAME:-}" ]]; then
  docker tag "$BACKEND_TAG" "${DOCKERHUB_USERNAME}/$BACKEND_TAG"
  docker tag "$FRONTEND_TAG" "${DOCKERHUB_USERNAME}/$FRONTEND_TAG"
  echo "Built $BACKEND_TAG, $FRONTEND_TAG and registry tags ${DOCKERHUB_USERNAME}/$BACKEND_TAG, ${DOCKERHUB_USERNAME}/$FRONTEND_TAG"
else
  echo "Built $BACKEND_TAG and $FRONTEND_TAG (set DOCKERHUB_USERNAME to also tag for registry publication)"
fi
