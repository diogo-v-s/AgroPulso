# AgroPulso API — Documentação

## 1. Visão geral

| Item | Valor |
|---|---|
| Base URL (local) | `http://localhost:8080` |
| Formato | JSON (UTF-8) |
| Autenticação | Bearer JWT no header `Authorization` |
| Health check | `GET /actuator/health` (público) |
| Coleção Postman | `setup/AgroPulso.postman_collection.json` |

Todas as respostas de erro seguem o mesmo formato:

```json
{
  "timestamp": "2026-11-18T14:35:10.123Z",
  "status": 401,
  "error": "Unauthorized",
  "message": "Autenticacao necessaria ou token invalido",
  "path": "/api/properties",
  "fieldErrors": {}
}
```

---

## 2. Autenticação

### Fluxo

1. `POST /api/auth/register` ou `POST /api/auth/login` → retorna `accessToken` (JWT, 15 min) e `refreshToken` (7 dias)
2. Envie o access token em toda requisição: `Authorization: Bearer <accessToken>`
3. Quando expirar, `POST /api/auth/refresh` com o refresh token → emite novos tokens e **revoga o antigo** (rotação)
4. `POST /api/auth/logout` revoga todos os refresh tokens do usuário

> O refresh token é armazenado no banco apenas como **hash SHA-256**. O token em claro aparece só na resposta do login/refresh.

### Perfis (`role`)

| Perfil | Permissão |
|---|---|
| `PRODUTOR` | acesso somente às próprias propriedades |
| `AGRONOMO` | pode ser atribuído a propriedades e acessá-las |
| `ADMIN` | tudo, incluindo endpoints de ingestão e auditoria |

---

## 3. Endpoints

### 3.1 Autenticação

| Método | Rota | Público | Descrição |
|---|---|---|---|
| POST | `/api/auth/register` | ✅ | Cadastra usuário (sempre `PRODUTOR`) |
| POST | `/api/auth/login` | ✅ | Login |
| POST | `/api/auth/refresh` | ✅ | Renova tokens (rotação) |
| POST | `/api/auth/logout` | ❌ | Revoga tokens |
| GET | `/api/auth/me` | ❌ | Usuário autenticado |

**Register / Login — request**
```json
{ "name": "Diogo", "email": "diogo@agropulso.test", "password": "senha12345" }
```
`name` é obrigatório apenas no register.

**Response (201 / 200)**
```json
{
  "accessToken": "eyJhbGciOiJIUzM4NCJ9...",
  "refreshToken": "NinsnUcy7L-QPGjleHO_oXIvnFsV4vEimBtX6_nPEOI",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "27764eca-6a1c-4109-9e09-8fee7a0db699",
    "name": "Diogo",
    "email": "diogo@agropulso.test",
    "role": "ADMIN"
  }
}
```

**Refresh — request**
```json
{ "refreshToken": "<token recebido no login>" }
```

**Erros:** `400` validação · `401` credenciais inválidas · `409` e-mail já cadastrado

---

### 3.2 Culturas

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/crops` | Lista culturas (Soja, Milho, Café, Trigo) |
| GET | `/api/crops/{id}` | Busca por id |
| GET | `/api/crops/{id}/stages` | Tabela de estágios fenológicos com GDD de início |

**Response de `/api/crops/{id}/stages`**
```json
[
  { "code": "GERMINACAO", "name": "Germinação", "gddStart": 0.00, "sortOrder": 1 },
  { "code": "VEGETATIVO", "name": "Desenvolvimento vegetativo", "gddStart": 100.00, "sortOrder": 2 },
  { "code": "FLORACAO", "name": "Floração", "gddStart": 550.00, "sortOrder": 3 }
]
```
> Os limiares são estimativas iniciais por cultura (`V6__crop_stages.sql`) e podem ser
> ajustados por cultivar/região. O estágio exibido é sempre uma **estimativa** baseada em GDD.

**Response de `/api/crops/{id}`**
```json
{
  "id": "11111111-1111-1111-1111-111111111111",
  "name": "Soja",
  "baseTempC": 10.00,
  "maxStressTempC": 35.00,
  "minStressTempC": 5.00,
  "referenceRain14d": 70.00,
  "referenceRain30d": 150.00,
  "cycleDays": 120
}
```

---

### 3.3 Propriedades

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/properties` | Lista propriedades acessíveis |
| POST | `/api/properties` | Cria (geocodifica o endereço) |
| GET | `/api/properties/{id}` | Busca |
| PUT | `/api/properties/{id}` | Atualiza (somente dono) |
| DELETE | `/api/properties/{id}` | Exclui (somente dono) |
| GET | `/api/properties/{id}/plots` | Lista talhões da propriedade |

**Request (POST/PUT)**
```json
{
  "name": "Fazenda Teste",
  "address": "Rodovia BR-100, km 12",
  "city": "Londrina",
  "state": "PR"
}
```

**Response**
```json
{
  "id": "254fe2d7-2b89-4869-b8e1-d695b10d506f",
  "name": "Fazenda Teste",
  "address": "Rua Principal, 100",
  "latitude": null,
  "longitude": null,
  "city": "Londrina",
  "state": "PR"
}
```
> `latitude`/`longitude` ficam `null` se a geocodificação falhar. Os talhões têm coordenadas próprias, usadas na ingestão.

---

### 3.4 Talhões

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/properties/{propertyId}/plots` | Cria talhão + 3 regras de alerta padrão |
| GET | `/api/plots/{id}` | Busca |
| PUT | `/api/plots/{id}` | Atualiza |
| DELETE | `/api/plots/{id}` | Exclui |
| GET | `/api/plots/{id}/indicators` | Histórico de indicadores (últimos 90 dias) |
| GET | `/api/plots/{id}/rain-series?days=14` | Série diária de chuva (1–90 dias, padrão 14) para comparar talhões |
| GET | `/api/plots/{id}/spray-windows` | Janelas de aplicação classificadas (Ideal/Atenção/Desfavorável) |

**Request**
```json
{
  "name": "Talhao A",
  "areaHa": 12.5,
  "latitude": -23.3,
  "longitude": -51.1,
  "cropId": "11111111-1111-1111-1111-111111111111",
  "plantingDate": "2026-10-01"
}
```

**Response**
```json
{
  "id": "a453b754-eb04-47b1-a2a6-da46b5d117dd",
  "propertyId": "254fe2d7-2b89-4869-b8e1-d695b10d506f",
  "name": "Talhao A",
  "areaHa": 12.5,
  "latitude": -23.3,
  "longitude": -51.1,
  "cropId": "11111111-1111-1111-1111-111111111111",
  "cropName": "Soja",
  "plantingDate": "2026-10-01"
}
```

**Regras padrão criadas:** estresse térmico ≥ 3 dias (`CRITICAL`), seca ≥ 10 dias (`WARNING`), chuva prevista > 100 mm (`WARNING`).

---

### 3.5 Indicadores

**GET `/api/plots/{id}/indicators` — response**
```json
[
  {
    "plotId": "a453b754-eb04-47b1-a2a6-da46b5d117dd",
    "calculatedDate": "2026-11-18",
    "gddAccumulated": 510.76,
    "heatStressDays": 0,
    "coldStressDays": 0,
    "rain14dMm": 58.86,
    "rain30dMm": 138.72,
    "dryDays": 3,
    "forecastRain7dMm": 0.00,
    "status": "OK",
    "stageCode": "FLORACAO",
    "stageName": "Floração",
    "nextStageName": "Enchimento de grãos",
    "gddToNextStage": 110.00
  }
]
```

| Campo | Significado |
|---|---|
| `gddAccumulated` | Graus-dia acumulados desde o plantio |
| `heatStressDays` | dias com Tmáx acima do limite da cultura |
| `coldStressDays` | dias com Tmín abaixo do limite da cultura |
| `rain14dMm` / `rain30dMm` | chuva acumulada em 14/30 dias |
| `dryDays` | dias secos consecutivos (precipitação < 1 mm) |
| `forecastRain7dMm` | chuva prevista nos próximos 7 dias |
| `status` | `OK`, `ATTENTION` ou `CRITICAL` (calor em floração/enchimento antecipa `CRITICAL`) |
| `stageCode` / `stageName` | estágio fenológico **estimado** pelo GDD acumulado |
| `nextStageName` / `gddToNextStage` | próximo estágio e GDD restantes (`null` no último estágio) |

**GET `/api/plots/{id}/rain-series?days=14` — response**
```json
{
  "plotId": "a453b754-eb04-47b1-a2a6-da46b5d117dd",
  "plotName": "Talhao A",
  "days": [
    { "date": "2026-11-11", "rainMm": null },
    { "date": "2026-11-12", "rainMm": 3.20 }
  ]
}
```
> `rainMm: null` = dia sem leitura (não é zero). O dashboard acumula os valores e mantém a lacuna no gráfico.
> Todos os indicadores/series são validados contra as propriedades acessíveis do usuário.

**GET `/api/plots/{id}/spray-windows` — response (resumo)**
```json
{
  "plotId": "a453b754-eb04-47b1-a2a6-da46b5d117dd",
  "plotName": "Talhao A",
  "source": "OPENWEATHER",
  "demo": false,
  "thresholds": {
    "windMinMs": 0.5, "windMaxMs": 5.0,
    "humidityMinPct": 50, "humidityMaxPct": 85,
    "tempMaxC": 30, "rainProbabilityMaxPct": 30, "rainMmMax": 0.5
  },
  "windows": [
    {
      "start": "2026-11-25T12:00:00",
      "end": "2026-11-25T15:00:00",
      "tempC": 25.0, "humidityPct": 65.0,
      "windSpeedMs": 3.0, "rainProbabilityPct": 10,
      "rainMm": 0,
      "classification": "IDEAL",
      "reasons": []
    }
  ]
}
```

| Classificação | Critério resumido |
|---|---|
| `IDEAL` | Todas as variáveis dentro dos limites |
| `ATTENTION` | Umidade/temperatura/chuva em faixa de risco moderado, vento muito calmo (inversão) ou dado ausente |
| `UNFAVORABLE` | Vento acima do máximo (deriva), chuva provável/prevista forte, calor ou umidade muito baixa |

> `demo: true` indica previsão sintética (`MOCK_FORECAST`). Limites configuráveis via
> `SPRAY_*` em `application.yaml`. É recomendação indicativa, não bloqueio operacional:
> confirme no campo e siga a recomendação do produto.

---

### 3.6 Alertas

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/alerts` | Lista alertas **abertos** do usuário (padrão) |
| GET | `/api/alerts?status=ACKNOWLEDGED` | Lista por status (`OPEN`, `ACKNOWLEDGED`, `RESOLVED`) |
| GET | `/api/alerts?status=ALL` | Histórico completo do usuário |
| PATCH | `/api/alerts/{id}/status?status=RESOLVED` | Atualiza status; corpo opcional com observação |

Status aceitos: `OPEN`, `ACKNOWLEDGED`, `RESOLVED`. Transições permitidas:
`OPEN → ACKNOWLEDGED → RESOLVED`, com atalho `OPEN → RESOLVED` e reabertura
(`RESOLVED/ACKNOWLEDGED → OPEN`). Status igual é no-op. Transições inválidas retornam `400`.

**Corpo opcional do PATCH**
```json
{ "resolutionNote": "Irrigação acionada" }
```
Ao resolver, o sistema grava `resolutionNote` (até 240 caracteres), `resolvedBy` e `resolvedAt`.
Ao reabrir, esses campos são limpos. Toda mudança de status gera log de auditoria.

**Response**
```json
{
  "id": "4b396440-a9db-4016-9a5a-856d461e2204",
  "plotId": "145102a2-3aa1-424f-9838-7f02da5f70f8",
  "plotName": "Sitio Norte - Talhao 2",
  "type": "HEAT_STRESS",
  "severity": "CRITICAL",
  "title": "Calor extremo previsto",
  "message": "Previsao de temperatura maxima de 38 C nos proximos dias...",
  "alertDate": "2026-11-18",
  "status": "RESOLVED",
  "resolutionNote": "Irrigação acionada",
  "resolvedBy": "8c1f1a20-0f4a-4c33-9f1e-2b6a7d5e4c10",
  "resolvedAt": "2026-11-24T14:32:10Z"
}
```

> Alertas não duplicam: existe no máximo um alerta por `(talhão, tipo, data)`.

---

### 3.7 Dashboard

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/dashboard` | Todas as propriedades acessíveis (padrão) |
| GET | `/api/dashboard?propertyId={uuid}` | Filtra KPIs, mapa, gráficos e alertas por propriedade |

> O `propertyId` é validado no backend contra as propriedades acessíveis; um ID de outro
> usuário retorna `404`. Sem parâmetro, mantém-se "Todas as propriedades".

**GET `/api/dashboard`**
```json
{
  "totalProperties": 3,
  "totalPlots": 5,
  "openAlerts": 7,
  "indicators": [ /* indicador mais recente de cada talhão */ ],
  "recentAlerts": [ /* até 5 alertas abertos */ ],
  "plots": [
    {
      "plotId": "145102a2-3aa1-424f-9838-7f02da5f70f8",
      "name": "Talhao 2",
      "propertyName": "Sitio Norte",
      "latitude": -23.31,
      "longitude": -51.12,
      "status": "CRITICAL"
    }
  ]
}
```

> `plots` já traz coordenadas, nome da propriedade e status do indicador — o mapa não faz
> chamadas adicionais de propriedades/talhões. O **status operacional** do dashboard vem dos
> alertas abertos; o **risco climático** vem dos indicadores e permanece mesmo após resolver alertas.

---

### 3.8 Diário de campo

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/plots/{id}/field-diary?days=14` | Leituras manuais + comparação + atividades do talhão |
| POST | `/api/plots/{id}/field-diary/rain` | Registra/atualiza leitura do pluviômetro (upsert por talhão+data) |
| DELETE | `/api/plots/{id}/field-diary/rain/{readingId}` | Exclui leitura |
| POST | `/api/plots/{id}/field-diary/activities` | Registra atividade de manejo |
| DELETE | `/api/plots/{id}/field-diary/activities/{activityId}` | Exclui atividade |

**Request — leitura**
```json
{ "date": "2026-11-25", "rainMm": 12.5, "note": "Leitura da manhã" }
```

**Request — atividade**
```json
{ "date": "2026-11-25", "type": "ADUBACAO", "product": "Urea", "note": "Antes da chuva" }
```
Tipos: `ADUBACAO`, `PULVERIZACAO`, `IRRIGACAO`, `COLHEITA`, `OUTRO`.

**Response (resumo)**
```json
{
  "plotId": "a453b754-eb04-47b1-a2a6-da46b5d117dd",
  "plotName": "Talhao A",
  "days": 14,
  "readings": [ /* leituras manuais */ ],
  "comparison": [
    { "date": "2026-11-25", "manualMm": 12.5, "automaticMm": 10.0, "deltaMm": 2.5 }
  ],
  "manualTotalMm": 12.5,
  "automaticTotalMm": 10.0,
  "ratio": 1.25,
  "activities": [ /* até 50 atividades recentes */ ]
}
```

> A leitura manual **nunca altera** `climate_readings` nem os indicadores: fica em
> `manual_rain_readings` apenas para comparação/calibração. `ratio` e `deltaMm` são informativos.

---

### 3.9 Ingestão (somente ADMIN)

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/ingestion/history` | Busca histórico no NASA POWER, recalcula indicadores e avalia alertas |
| POST | `/api/ingestion/forecast` | Busca previsão no OpenWeather |

**Response**
```json
{ "status": "Ingestao historica concluida" }
```

O scheduler executa automaticamente: histórico diário às **06:00** e previsão a cada **6 horas**. A chamada manual é idempotente (upsert por talhão + data + fonte).

> Sem `OPENWEATHER_API_KEY`, a previsão é ignorada com um aviso no log — o histórico do NASA POWER continua funcionando.

---

## 4. Códigos de status

| Código | Situação |
|---|---|
| `200` | OK |
| `201` | Criado |
| `204` | Excluído / logout |
| `400` | Validação de campos (`fieldErrors` preenchido) |
| `401` | Sem token, token inválido ou credenciais erradas |
| `403` | Sem permissão (perfil ou propriedade) |
| `404` | Recurso não encontrado |
| `409` | E-mail duplicado / violação de integridade |
| `500` | Erro inesperado |

## 5. Segurança e isolamento

-Todo endpoint (exceto register/login/refresh/health) exige Bearer token
-Toda consulta é filtrada pelas propriedades do usuário autenticado, inclusive com `ADMIN` não havendo bypass de isolamento de dados
-Ações sensíveis (criar/excluir propriedade ou talhão, login, logout, refresh) são registradas em `login_history` / `audit_logs`
-CORS liberado apenas para `http://localhost:4200` em desenvolvimento
