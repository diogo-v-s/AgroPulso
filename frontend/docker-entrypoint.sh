#!/bin/sh
set -eu

# Escreve a configuracao de runtime lida pelo Angular (see core/api-base.ts).
# - Render: API_BASE_URL=https://agropulso-backend.onrender.com (browser chama direto, CORS)
# - Local:  vazio -> Angular usa /api relativo e o proxy do Nginx repassa ao backend
cat > /usr/share/nginx/html/config.js <<EOF
window.APRO_API_URL = "${API_BASE_URL:-}";
EOF

exec nginx -g 'daemon off;'
