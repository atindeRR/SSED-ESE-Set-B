#!/usr/bin/env bash
set -euo pipefail
: "${DOCKERHUB_USERNAME:?Set DOCKERHUB_USERNAME to your Docker Hub account first}"
TAG="${IMAGE_TAG:-latest}"
if ! docker info 2>/dev/null | grep -q 'Username:'; then
  echo 'Docker CLI is not authenticated. Run: docker login' >&2
  exit 1
fi
docker push "${DOCKERHUB_USERNAME}/food-ordering-backend:${TAG}"
docker push "${DOCKERHUB_USERNAME}/food-ordering-frontend:${TAG}"
