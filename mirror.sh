#!/bin/sh
# Optional fallback for Docker Hub rate limiting on a new node.
set -eu
docker pull mirror.gcr.io/library/node:22-alpine
docker tag mirror.gcr.io/library/node:22-alpine node:22-alpine
docker exec setb-k3s crictl pull mirror.gcr.io/library/mysql:8.4
docker exec setb-k3s ctr images tag --force mirror.gcr.io/library/mysql:8.4 docker.io/library/mysql:8.4
