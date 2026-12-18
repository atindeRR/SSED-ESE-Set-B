#!/usr/bin/env bash
# Build and tag both application images. Set DOCKERHUB_USER and PUSH=1 to push.
set -euo pipefail

DOCKERHUB_USER="${DOCKERHUB_USER:-gochistuff}"
REPO_ROOT="${1:-.}"

if [[ -z "$DOCKERHUB_USER" ]]; then
  echo "ERROR: set DOCKERHUB_USER to your Docker Hub username (default: gochistuff)." >&2
  exit 1
fi

FRONTEND_IMAGE="${DOCKERHUB_USER}/food-ordering-frontend:v1"
BACKEND_IMAGE="${DOCKERHUB_USER}/food-ordering-backend:v1"

echo "Building $FRONTEND_IMAGE ..."
docker build -t "$FRONTEND_IMAGE" "$REPO_ROOT/frontend"

echo "Building $BACKEND_IMAGE ..."
docker build -t "$BACKEND_IMAGE" "$REPO_ROOT/backend"

if [[ "${PUSH:-0}" == "1" ]]; then
  echo "Pushing images (run 'docker login' first if needed) ..."
  docker push "$FRONTEND_IMAGE"
  docker push "$BACKEND_IMAGE"
else
  echo "Built locally. Re-run with PUSH=1 to push to Docker Hub."
fi
echo
echo "Remember to use the same username in k8s/05-backend.yaml and k8s/06-frontend.yaml"
echo "(or run: bash scripts/configure-images.sh $DOCKERHUB_USER)."
