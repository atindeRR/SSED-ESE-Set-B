#!/usr/bin/env bash
set -euo pipefail

# Build, tag, and optionally push Docker images for food-ordering-backend and food-ordering-frontend.
# Usage:
#   DOCKERHUB_USERNAME=youruser VERSION=1.0.0 ./scripts/build-push.sh
#   SKIP_PUSH=true VERSION=local ./scripts/build-push.sh

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="${VERSION:-1.0.0}"
DOCKERHUB_USERNAME="${DOCKERHUB_USERNAME:-}"
SKIP_PUSH="${SKIP_PUSH:-false}"

BACKEND_LOCAL_IMAGE="food-ordering-backend:${VERSION}"
FRONTEND_LOCAL_IMAGE="food-ordering-frontend:${VERSION}"

echo "Building backend image: ${BACKEND_LOCAL_IMAGE}"
docker build -t "${BACKEND_LOCAL_IMAGE}" "${ROOT_DIR}/backend"

echo "Building frontend image: ${FRONTEND_LOCAL_IMAGE}"
docker build -t "${FRONTEND_LOCAL_IMAGE}" "${ROOT_DIR}/frontend"

if [[ -z "${DOCKERHUB_USERNAME}" ]]; then
  echo ""
  echo "DOCKERHUB_USERNAME is not set; skipping Docker Hub tagging and push."
  echo "Built local images:"
  echo "  - ${BACKEND_LOCAL_IMAGE}"
  echo "  - ${FRONTEND_LOCAL_IMAGE}"
  echo ""
  echo "To tag and push to Docker Hub later:"
  echo "  docker login"
  echo "  DOCKERHUB_USERNAME=<your-dockerhub-username> VERSION=${VERSION} ./scripts/build-push.sh"
  exit 0
fi

BACKEND_REMOTE_IMAGE="${DOCKERHUB_USERNAME}/food-ordering-backend:${VERSION}"
FRONTEND_REMOTE_IMAGE="${DOCKERHUB_USERNAME}/food-ordering-frontend:${VERSION}"

echo "Tagging images for Docker Hub..."
docker tag "${BACKEND_LOCAL_IMAGE}" "${BACKEND_REMOTE_IMAGE}"
docker tag "${FRONTEND_LOCAL_IMAGE}" "${FRONTEND_REMOTE_IMAGE}"

if [[ "${SKIP_PUSH}" == "true" ]]; then
  echo "SKIP_PUSH=true set; skipping docker push."
else
  echo "Pushing images to Docker Hub..."
  if ! docker push "${BACKEND_REMOTE_IMAGE}"; then
    echo "ERROR: Failed to push ${BACKEND_REMOTE_IMAGE}. Run 'docker login' first." >&2
    exit 1
  fi
  if ! docker push "${FRONTEND_REMOTE_IMAGE}"; then
    echo "ERROR: Failed to push ${FRONTEND_REMOTE_IMAGE}. Run 'docker login' first." >&2
    exit 1
  fi
fi

echo ""
echo "Final image references:"
echo "  Backend : ${BACKEND_REMOTE_IMAGE}"
echo "  Frontend: ${FRONTEND_REMOTE_IMAGE}"
