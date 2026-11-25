#!/bin/sh
set -eu

# Substitui ${BACKEND_URL} no template e grava a config final do Nginx.
# O valor padrao mantem o docker-compose local funcionando.
export BACKEND_URL="${BACKEND_URL:-http://backend:8080}"
envsubst '${BACKEND_URL}' < /etc/nginx/templates/nginx.conf.template > /etc/nginx/conf.d/default.conf

exec nginx -g 'daemon off;'
