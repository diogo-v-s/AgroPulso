# AgroPulso

Monitoramento climático inteligente para agricultura. O produtor cadastra suas propriedades e talhões, o sistema busca **dados climáticos reais** de fontes públicas, calcula **indicadores agronômicos** (GDD, estresse térmico, déficit hídrico) e gera **alertas acionáveis** em um dashboard com mapa e gráficos.

> "O pulso do campo transformado em decisão."

## Stack

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 4.1.2, Spring Security (JWT + refresh), Spring Data JPA, Flyway, Bean Validation |
| Banco | PostgreSQL 16 (via Docker) |
| Frontend | Angular 22 (standalone, signals), Leaflet (mapa), Chart.js |
| Dados externos | NASA POWER (histórico), OpenWeather (previsão), Nominatim/OSM (geocodificação) |
| Infra | Docker + Docker Compose, GitHub Actions, deploy em PaaS |

## Estrutura de pastas

```
.
├── setup/                     # scripts de ambiente e logs
├── docs/                      # especificação e decisões
├── backend/                   # Spring Boot (API REST)
│   └── src/main/
│       ├── java/com/agropulso/
│       │   ├── config/        # Security, Async, Scheduling, CORS
│       │   ├── security/      # JWT, filtros, UserDetails
│       │   ├── domain/        # entidades, enums, repositórios
│       │   ├── service/       # regras de negócio
│       │   ├── integration/   # clientes NASA POWER, OpenWeather, Nominatim
│       │   ├── scheduler/     # ingestão agendada
│       │   └── web/           # controllers, DTOs, exception handler
│       └── resources/
│           ├── db/migration/  # Flyway
│           └── application*.yml
└── frontend/                  # Angular (SPA)
    └── src/app/
        ├── core/              # auth, interceptor, guards
        ├── shared/            # componentes, pipes, modelos
        └── features/          # auth, dashboard, propriedades, talhões, alertas
```

## Como funciona (resumo)

1. Cadastro de propriedade → geocodificação automática (Nominatim) → latitude/longitude
2. Cadastro de talhão → cultura, área, data de plantio
3. Scheduler consulta NASA POWER (histórico) e OpenWeather (previsão) e grava leituras com **upsert** (talhão + data + fonte)
4. Serviço calcula indicadores: **GDD**, dias de estresse térmico, chuva acumulada, dias secos, previsão de chuva
5. Regras de alerta comparam indicadores com limites → geram alertas
6. Angular exibe mapa, gráficos, indicadores e alertas via API REST

## Como rodar localmente

```powershell
# 1. subir o Postgres
docker compose up -d postgres

# 2. rodar a API (baixa o Maven automaticamente na primeira vez)
cd backend
.\mvnw.cmd spring-boot:run
```

A API fica em `http://localhost:8080`. O Flyway cria o schema e semeia as culturas na primeira inicialização.

Variáveis de ambiente: copie `.env.example` e ajuste. A `OPENWEATHER_API_KEY` é opcional — sem ela, a previsão é ignorada e o histórico do NASA POWER continua funcionando.

Para inspecionar o banco: `docker compose --profile tools up -d pgadmin` → `http://localhost:5050`.

## Roadmap

- **MVP**: auth JWT/RBAC, propriedades/talhões/culturas, ingestão, indicadores, alertas, dashboard, Docker + deploy
- **Fase 2**: sensores IoT, notificação por e-mail, relatórios PDF/CSV, comparação entre safras

## Documentação

- [`docs/especificacao.md`](docs/especificacao.md) — especificação funcional
- [`docs/api.md`](docs/api.md) — documentação completa da API REST
- `setup/AgroPulso.postman_collection.json` — coleção para importar no Postman
- `setup/seed-demo.ps1` — popula o banco com o cenário de demonstração
- [`docs/postman.md`](docs/postman.md) — como importar, configurar e testar a API no Postman/Newman
- [`docs/testes.md`](docs/testes.md) — suíte automatizada (33 testes backend + 5 frontend)
- [`docs/docker.md`](docs/docker.md) — containerização (Dockerfiles, Nginx, compose)
- [`docs/previsao.md`](docs/previsao.md) — alertas proativos e OpenWeather (previsão real)
- [`docs/ci.md`](docs/ci.md) — GitHub Actions (testes + build das imagens)
- [`docs/seguranca.md`](docs/seguranca.md) — auditoria de segurança e endurecimento
- [`docs/deploy.md`](docs/deploy.md) — deploy no Render (render.yaml + variáveis)
- [`docs/auth.md`](docs/auth.md) — cadastro completo, login e login com Google
