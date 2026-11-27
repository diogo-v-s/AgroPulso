#!/bin/sh
set -eu

# Substitui ${BACKEND_HOSTPORT} no template e grava a config final do Nginx.
# Valor padrao mantem o docker-compose local funcionando.
export BACKEND_HOSTPORT="${BACKEND_HOSTPORT:-backend:8080}"
envsubst '${BACKEND_HOSTPORT}' < /etc/nginx/templates/nginx.conf.template > /etc/nginx/conf.d/default.conf

exec nginx -g 'daemon off;'
