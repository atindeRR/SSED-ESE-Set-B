#!/usr/bin/env bash
# Build the multi-stage images, push them to Docker Hub and load them into kind.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DOCKERHUB_USER="${DOCKERHUB_USER:-satyam3120}"
TAG="${TAG:-v1}"
CLUSTER="${KIND_CLUSTER:-food-ordering}"

docker build -t "${DOCKERHUB_USER}/food-backend:${TAG}" "${ROOT}/backend"
docker build -t "${DOCKERHUB_USER}/food-frontend:${TAG}" "${ROOT}/frontend"

# Push to Docker Hub (requires docker login)
docker push "${DOCKERHUB_USER}/food-backend:${TAG}"
docker push "${DOCKERHUB_USER}/food-frontend:${TAG}"

# Load the exact images into the local kind cluster so deployment is instant/offline-safe
"${ROOT}/scripts/load-image-into-kind.sh" \
  "${DOCKERHUB_USER}/food-backend:${TAG}" \
  "${DOCKERHUB_USER}/food-frontend:${TAG}"
