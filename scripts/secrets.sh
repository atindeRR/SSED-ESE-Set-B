#!/usr/bin/env bash
set -euo pipefail
umask 077
if [[ ! -f k8s/mysql.env ]]; then
  {
    echo "MYSQL_USER=foodapp"
    echo "MYSQL_PASSWORD=$(openssl rand -hex 24)"
    echo "MYSQL_ROOT_PASSWORD=$(openssl rand -hex 24)"
  } > k8s/mysql.env
fi
if [[ ! -f monitoring/grafana.env ]]; then
  echo "GF_SECURITY_ADMIN_PASSWORD=$(openssl rand -hex 24)" > monitoring/grafana.env
fi
