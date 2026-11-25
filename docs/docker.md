# Containerização — AgroPulso

## Arquivos criados

| Arquivo | Função |
|---|---|
| `backend/Dockerfile` | Multi-stage: build (JDK 21 + Maven Wrapper) → runtime (JRE 21, usuário não-root, curl p/ healthcheck) |
| `backend/.dockerignore` | Exclui `target/`, testes, `.git`, logs |
| `frontend/Dockerfile` | Multi-stage: build (Node 22 + Angular) → runtime (Nginx) |
| `frontend/.dockerignore` | Exclui `node_modules/`, `dist/`, specs |
| `frontend/nginx.conf` | Proxy reverso `/api` → `backend:8080` + SPA fallback + cache de assets |
| `frontend/proxy.conf.json` | Proxy `/api` → `localhost:8080` no **dev server** (`ng serve`) |
| `docker-compose.yml` | Orquestra `postgres` + `backend` + `frontend` (+ `pgadmin` opcional) |

## Mudança no front

Os services trocaram `http://localhost:8080/api` por **`/api` relativo**.
- Em dev: o `ng serve` usa `proxy.conf.json` e repassa ao backend local
- Em prod: o Nginx repassa ao container `backend`

Resultado: **sem CORS em produção** e a URL do back não é exposta.

## Como rodar

```powershell
# Sobe tudo (primeira vez ou após mudanças)
docker compose up --build -d

# Acompanhar logs
docker compose logs -f

# Status / health
docker compose ps

# Parar
docker compose down

# Inspecionar banco (opcional)
docker compose --profile tools up -d pgadmin   # http://localhost:5050
```

## URLs

| Serviço | URL |
|---|---|
| Front (landing + app) | `http://localhost` |
| API direta | `http://localhost:8080` |
| API via proxy (usada pelo front) | `http://localhost/api` |
| Health da API | `http://localhost:8080/actuator/health` |

## Validação (24/11/2026)

- `docker compose build` → imagens `agropulso-backend` e `agropulso-frontend` construídas ✅
- `docker compose up -d` → 3 containers `healthy`/`Up` ✅
- Landing page via `http://localhost` → HTTP 200, sem erros no console ✅
- Login via proxy `/api/auth/login` → 200 com JWT ✅
- Testes: backend **33** ✅ / frontend **5** ✅

## Variáveis de ambiente

Ver `.env.example`. No compose, o backend usa o host `postgres` (nome do serviço) na URL JDBC, não `localhost`.
