#!/usr/bin/env bash
set -euo pipefail

DOCKERHUB_USERNAME="${1:-${DOCKERHUB_USERNAME:-}}"
TAG="${2:-${IMAGE_TAG:-1.0.0}}"

if [[ -z "$DOCKERHUB_USERNAME" ]]; then
  echo "Usage: DOCKERHUB_USERNAME=<username> $0 [username] [tag]"
  exit 1
fi

sed -i.bak "s|image: .*/food-ordering-backend:.*|image: ${DOCKERHUB_USERNAME}/food-ordering-backend:${TAG}|g" k8s/05-backend.yaml
sed -i.bak "s|image: .*/food-ordering-frontend:.*|image: ${DOCKERHUB_USERNAME}/food-ordering-frontend:${TAG}|g" k8s/06-frontend.yaml
rm -f k8s/05-backend.yaml.bak k8s/06-frontend.yaml.bak

echo "Updated manifests to ${DOCKERHUB_USERNAME}/food-ordering-{backend,frontend}:${TAG}"
