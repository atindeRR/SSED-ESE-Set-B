source lab/env.sh
for pair in frontend:ui backend:api; do
  tag=localhost:5000/setb-${pair#*:}:v1
  docker build -t "$tag" "${pair%:*}"
  docker push "$tag"
done
