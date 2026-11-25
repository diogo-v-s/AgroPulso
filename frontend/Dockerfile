# ============================================================
# AgroPulso Front — Dockerfile multi-stage
# Build: Node 22 + Angular CLI | Runtime: Nginx (estático + proxy /api)
# ============================================================

# ---- Stage 1: build ----
FROM node:22-alpine AS build
WORKDIR /workspace

COPY package*.json ./
RUN npm ci

COPY . .
RUN npm run build -- --configuration production

# ---- Stage 2: runtime ----
FROM nginx:1.27-alpine AS runtime

# envsubst para resolver ${BACKEND_URL} no template do Nginx
RUN apk add --no-cache gettext

COPY nginx.conf.template /etc/nginx/templates/nginx.conf.template
COPY docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh

# Copia o bundle gerado (Angular 22 -> dist/<project>/browser)
COPY --from=build /workspace/dist/agropulso-frontend/browser /usr/share/nginx/html

EXPOSE 80
ENTRYPOINT ["/docker-entrypoint.sh"]
