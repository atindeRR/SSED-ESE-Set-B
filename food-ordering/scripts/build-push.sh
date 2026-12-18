#!/usr/bin/env bash
# Usage: DOCKERHUB_USER=yourname ./scripts/build-push.sh [tag]
set -euo pipefail
: "${DOCKERHUB_USER:?Set DOCKERHUB_USER to your Docker Hub username}"
TAG="${1:-v1}"
cd "$(dirname "$0")/.."
docker build -t "$DOCKERHUB_USER/food-backend:$TAG"  ./backend
docker build -t "$DOCKERHUB_USER/food-frontend:$TAG" ./frontend
docker login
docker push "$DOCKERHUB_USER/food-backend:$TAG"
docker push "$DOCKERHUB_USER/food-frontend:$TAG"
echo "Pushed: $DOCKERHUB_USER/food-backend:$TAG and $DOCKERHUB_USER/food-frontend:$TAG"
