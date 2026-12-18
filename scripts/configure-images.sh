#!/usr/bin/env bash
# Update Docker Hub image references in the Kubernetes manifests.
# Usage: bash scripts/configure-images.sh [dockerhub-username]   (default: gochistuff)
set -euo pipefail

DOCKERHUB_USER="${1:-${DOCKERHUB_USER:-gochistuff}}"
if [[ -z "$DOCKERHUB_USER" ]]; then
  echo "Usage: bash scripts/configure-images.sh [dockerhub-username]" >&2
  exit 1
fi

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
sed -i -E "s|image: [^[:space:]]*/food-ordering-backend:v1|image: ${DOCKERHUB_USER}/food-ordering-backend:v1|" \
  "$REPO_ROOT/k8s/05-backend.yaml"
sed -i -E "s|image: [^[:space:]]*/food-ordering-frontend:v1|image: ${DOCKERHUB_USER}/food-ordering-frontend:v1|" \
  "$REPO_ROOT/k8s/06-frontend.yaml"
echo "Updated image references to ${DOCKERHUB_USER}/food-ordering-{backend,frontend}:v1"
