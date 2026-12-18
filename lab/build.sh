source lab/env.sh
# Publishing requires an explicit Docker Hub namespace and a new version.
: "${DOCKERHUB_USER:?Set DOCKERHUB_USER to your Docker Hub username}"
: "${VERSION:?Set VERSION to a new tag such as v2}"
for pair in frontend:ui backend:api; do
  tag=docker.io/$DOCKERHUB_USER/setb-${pair#*:}:$VERSION
  docker build -t "$tag" "${pair%:*}"
  docker push "$tag"
done
