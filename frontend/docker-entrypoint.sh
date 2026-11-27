#!/bin/sh
set -eu

# 1) Config de runtime lida pelo Angular (core/api-base.ts).
#    Render: API_BASE_URL=https://agropulso-backend.onrender.com -> browser chama direto (CORS)
#    Local:  vazio -> Angular usa /api relativo (proxy do Nginx, se houver)
cat > /usr/share/nginx/html/config.js <<EOF
window.APRO_API_URL = "${API_BASE_URL:-}";
EOF

# 2) Instalar a config do Nginx (template nao tem variaveis; cp preserva $uri do try_files)
cp /etc/nginx/templates/nginx.conf.template /etc/nginx/conf.d/default.conf

exec nginx -g 'daemon off;'
