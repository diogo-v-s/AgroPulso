# Testes automatizados — AgroPulso

## Resultado (24/11/2026)

| Suíte | Comando | Testes | Status |
|---|---|---|---|
| Backend (unitários + integração) | `.\mvnw.cmd test` | **68** | ✅ 0 falhas |
| Frontend (Vitest) | `npx ng test --watch=false` | **7** | ✅ 0 falhas |

## Backend

### Unitários (Mockito, rápidos, sem Docker)
- **`AuthServiceTest` (7)** — login com credenciais corretas, normalização de e-mail, senha errada vs. usuário inexistente (mesmo comportamento, sem vazar enumeração), rotação do refresh token, refresh revogado, logout revogando todos os tokens
- **`IndicatorServiceTest` (8)** — GDD por `(Tmáx+Tmín)/2 − Tbase` (não `tempAvg`), fallback para `tempAvg`, estágio e GDD para o próximo, calor em floração elevando a `CRITICAL`, status `CRITICAL` por calor previsto, `ATTENTION` por seca prevista, `OK`, e retorno `null` sem histórico
- **`AlertServiceTest` (12)** — alertas de calor/seca/chuva **usando previsão**, ausência de alerta abaixo do limiar, não duplicação por `(talhão, tipo, data)`, mensagem com fase fenológica, resolução com observação/quem/quando, resolução direta sem observação, rejeição de transição inválida, reabertura limpando a resolução, idempotência e listagem `status=ALL`
- **`SprayWindowServiceTest` (8)** — janela ideal, atenção por umidade, desfavorável por vento/chuva, dado incompleto, limites configuráveis, flag de demo e isolamento do talhão
- **`FieldDiaryServiceTest` (6)** — leitura manual com usuário, upsert no mesmo dia, atividade de manejo, comparação sem alterar a série automática, isolamento e exclusão entre talhões

### Integração (Testcontainers + Postgres real)
- **`PropertyIsolationIT` (3)** — isolamento multi-tenant: cada usuário vê só suas propriedades; acesso por ID de outro usuário retorna vazio; Flyway criou o schema
- **`AuthControllerIT` (5)** — MockMvc: login 200 com token (sem vazar `passwordHash`), senha errada 401, e-mail inválido 400 com `fieldErrors`, rota protegida 401 JSON, refresh público com rotação
- **`AlertLifecycleIT` (4)** — MockMvc + Postgres: resolver com observação e histórico `status=ALL`, transição inválida 400, reabertura limpando observação, dashboard entregando coordenadas/nome da propriedade
- **`DashboardFilterIT` (5)** — MockMvc + Postgres: dashboard sem/som filtro, propriedade de outro usuário 404, série de 14 dias com leitura no dia, isolamento de `rain-series` e `indicators`
- **`PhenologyIT` (3)** — MockMvc + Postgres: migration V6 com 5 estágios por cultura, endpoint `/api/crops/{id}/stages`, indicador expondo estágio/próximo/GDD restante
- **`SprayWindowIT` (2)** — MockMvc + Postgres: endpoint com limites expostos, classificação e flag `demo`, talhão de outro usuário 404
- **`FieldDiaryIT` (4)** — MockMvc + Postgres: migration V7, upsert de leitura, atividade, comparação manual/automática, exclusão, validação 400 e isolamento

> Container Postgres compartilhado em `AbstractPostgresIT`, iniciado via `@DynamicPropertySource` — evita incompatibilidade entre JUnit 6 (Spring Boot 4) e a extensão JUnit do Testcontainers.

## Frontend (Vitest — Angular 22 não usa mais Jasmine)
- **`app.spec.ts` (2)** — cria o componente raiz e renderiza o `router-outlet`
- **`auth.service.spec.ts` (3)** — login persiste token/usuário, logout limpa e navega, `isLoggedIn()` sem token
- **`dashboard-chart.spec.ts` (2)** — acumulação diária de chuva e preservação de lacunas sem leitura

## Como rodar

```powershell
# Backend (tudo, incluindo Testcontainers — precisa do Docker rodando)
cd backend
.\mvnw.cmd test

# Frontend
cd frontend
npx ng test --watch=false
```

Nota: no `pom.xml` o `maven-surefire-plugin` foi configurado com `**/*IT.java` para que `mvn test` inclua os testes de integração (por padrão o Surefire os exclui).
