#!/usr/bin/env bash
# Load a locally built/pulled Docker image into the kind node's containerd store.
# Works around Docker Desktop's containerd image store "docker save" multi-platform
# index issue, where `kind load docker-image` fails on missing non-amd64 manifests.
# Usage: scripts/load-image-into-kind.sh IMAGE [IMAGE...]
set -euo pipefail
NODE="${KIND_NODE:-food-ordering-control-plane}"
for image in "$@"; do
  echo "Loading ${image} into kind node ${NODE} ..."
  docker save "${image}" | docker exec -i "${NODE}" \
    ctr --namespace=k8s.io images import --platform linux/amd64 --digests \
    --snapshotter=overlayfs -
done
