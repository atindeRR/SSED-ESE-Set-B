source lab/env.sh
k apply -f k8s/00-namespace.yaml
k apply -f k8s/01-configmap.yaml
if [ -z "$(k get secret db-auth --ignore-not-found -o name)" ]; then
  sed -e "s/\${DB_PASS}/$(openssl rand -hex 24)/" -e "s/\${ROOT_PASS}/$(openssl rand -hex 24)/" k8s/02-secret.yaml | k create -f -
fi
k apply -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
k rollout status deploy/mysql --timeout=300s
k apply -f k8s/05-backend.yaml -f k8s/06-frontend.yaml
k rollout status deploy/backend --timeout=300s
k rollout status deploy/frontend --timeout=180s
k get pods,svc,pvc
