# Deploy no Render

## Arquivos

| Arquivo | Função |
|---|---|
| `render.yaml` | Define banco + 2 Web Services (infraestrutura como código) |
| `frontend/nginx.conf.template` | Proxy `/api` com `${BACKEND_URL}` substituído no runtime |
| `frontend/docker-entrypoint.sh` | Roda `envsubst` e inicia o Nginx |

## Como fazer o deploy

1. Crie conta no **https://render.com** com **Sign up with GitHub**
2. Faça push do `render.yaml` para `main`
3. No Render: **New → Blueprint → Connect o repo `AgroPulso`**
4. O Render lê o `render.yaml` e mostra os 3 serviços:
   - `agropulso-db` (Postgres free)
   - `agropulso-backend` (Web Service Docker)
   - `agropulso-frontend` (Web Service Docker)
5. Quando perguntado, preencha as variáveis `sync: false`:
   - `JWT_SECRET` → use o valor gerado (64 chars)
   - `OPENWEATHER_API_KEY` → chave real da OpenWeather
6. Clique em **Apply** e aguarde o build

> Alternativa: se o Render não mostrar "Blueprint", use **New → Web Service** manualmente seguindo `docs/ci.md` e configure os mesmos campos do `render.yaml`.

## Variáveis de ambiente

### Backend (automáticas via `fromDatabase`)
`PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, `PGPASSWORD` — o Render injeta do banco gerenciado. O `application.yaml` monta a URL JDBC a partir delas.

### Backend (manuais, `sync: false`)
| Variável | Valor |
|---|---|
| `JWT_SECRET` | chave forte de 64 caracteres |
| `OPENWEATHER_API_KEY` | chave real validada |
| `PROACTIVE_ENABLED` | `true` |
| `CORS_ALLOWED_ORIGINS` | `https://agropulso-frontend.onrender.com` |
| `GOOGLE_CLIENT_ID` | `1075316417481-mpancok2di8adsaoiub71pd7v3int1vr.apps.googleusercontent.com` |

### Frontend
| Variável | Valor |
|---|---|
| `BACKEND_URL` | `https://agropulso-backend.onrender.com` |

> Se você mudar o nome dos serviços no Render, ajuste `BACKEND_URL` e `CORS_ALLOWED_ORIGINS` no `render.yaml`.

## Ordem de inicialização

O Render sobe banco → backend → frontend. O backend espera o banco (healthcheck do Postgres embutido no `fromDatabase`), e o frontend tem `depends_on` do backend no Compose local; no Render, o `BACKEND_URL` é uma URL pública, então o front sobe independente.

## Depois do deploy

1. Acesse `https://agropulso-frontend.onrender.com`
2. Login: `diogo@agropulso.test` / `senha12345` (crie via cadastro se o banco estiver vazio)
3. Verifique `https://agropulso-backend.onrender.com/actuator/health` → `UP`
4. Vá em **Logs** no painel de cada serviço se algo falhar

## Free tier — atenção

- Serviços "dormem" após ~15 min sem requisições; a primeira chamada acorda (pode levar ~30–60s)
- O Postgres free tem limite de armazenamento e é apagado após 30 dias de inatividade
- Para portfólio é suficiente; para uso contínuo, upgrade para Starter

## Segredos

Nunca commite `.env`. No Render, as chaves ficam no painel (Environment) e são injetadas como variáveis. O `.env.example` no repo contém apenas placeholders.
