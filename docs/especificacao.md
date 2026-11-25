# AgroPulso — Especificação funcional (MVP)

## 1. Problema

O produtor rural toma decisões de manejo sem ter dados climáticos organizados: precisa consultar vários sites, não acompanha a evolução da chuva/temperatura do talhão e só percebe o estresse da lavoura tarde.

**Solução:** uma plataforma que reúne dados climáticos reais por talhão, calcula indicadores agronômicos e avisa o produtor quando algo sai do esperado.

## 2. Usuários e papéis

| Papel | Permissão |
|---|---|
| `PRODUTOR` | vê e gerencia suas próprias propriedades |
| `AGRONOMO` | pode ser atribuído a propriedades e acompanhar diferentes clientes |
| `ADMIN` | gestão de usuários, culturas e auditoria |

**Multi-tenant:** toda consulta é filtrada pelas propriedades às quais o usuário tem acesso (como dono ou membro). O `propertyId` nunca é confiado ao cliente sem validação.

## 3. Funcionalidades do MVP

### 3.1 Autenticação
- Cadastro e login com JWT (access token curto + refresh token com rotação)
- `GET /api/auth/me` retorna o usuário autenticado

### 3.2 Propriedades e talhões
- Cadastro de propriedade com endereço → **geocodificação automática**
- Cadastro de talhão: nome, área (ha), cultura, data de plantio e coordenadas
- Edição/exclusão com validação de acesso

### 3.3 Culturas
- Catálogo (soja, milho, café, trigo) com parâmetros:
  - temperatura base (Tbase) para GDD
  - limites de estresse térmico (Tmáx/Tmín)
  - chuva de referência em 14/30 dias
  - ciclo estimado em dias
- Gerenciado via `ADMIN`, semeado por migration

### 3.4 Ingestão climática
- Scheduler diário (histórico) + a cada 6h (previsão)
- NASA POWER: temperatura média/máx/mín, precipitação, radiação solar
- OpenWeather: previsão de 5 dias (temperatura, umidade, chuva)
- Gravação com **upsert** por `(talhão, data, fonte)` — reexecutar não duplica

### 3.5 Indicadores calculados
| Indicador | Regra |
|---|---|
| GDD acumulado | `Σ max(0, (Tmáx+Tmín)/2 − Tbase)` desde o plantio |
| Dias de estresse térmico | contagem de `Tmáx > limite` ou `Tmín < limite` |
| Chuva 14d / 30d | soma da precipitação no período |
| Dias secos consecutivos | dias seguidos com precipitação < 1 mm |
| Chuva prevista 7d | soma da previsão |
| Status | `OK`, `ATENCAO` ou `CRITICO` a partir dos limites, agravado por calor em floração/enchimento |
| Estágio fenológico | estágio **estimado** por `GDD acumulado` vs. tabela por cultura (`crop_stages`), com próximo estágio e GDD restante |

### 3.6 Alertas
- Regras configuráveis por talhão (tipo, limite, janela de dias, severidade)
- Tipos: calor extremo, frio, seca, chuva forte
- Alertas com status `ABERTO → RECONHECIDO → RESOLVIDO`
- Evita alertas duplicados para o mesmo talhão/tipo/data
- Mensagem do alerta inclui a fase fenológica estimada quando disponível

### 3.7 Dashboard
- Mapa (Leaflet) com os talhões (coordenadas e status já no response do dashboard)
- Cards com indicadores atuais
- Gráfico de série temporal (temperatura e chuva)
- Lista de alertas com ações
- Status operacional (alertas abertos) é distinto do risco técnico (indicadores): resolver
  um alerta altera o primeiro, mas não esconde o segundo
- Filtro global por propriedade (padrão "Todas") aplicado a KPIs, mapa, gráficos e alertas,
  validado no backend contra as propriedades acessíveis
- Comparação de chuva acumulada entre 2 ou mais talhões selecionáveis, a partir da série diária

### 3.8 Janelas de pulverização
- Cruzamento de vento, umidade relativa, temperatura e probabilidade/volume de chuva da previsão
- Classificação por ponto: `IDEAL`, `ATENÇÃO` (deriva/evaporação moderada) ou `DESFAVORÁVEL`
- Limites configuráveis por variável de ambiente `SPRAY_*`
- Exibe a fonte e sinaliza quando a previsão é demonstrativa (`MOCK_FORECAST`)
- Recomendação indicativa: não substitui vistoria nem a recomendação do produto

### 3.9 Diário de campo
- Leitura manual de pluviômetro por talhão/data (upsert), com usuário e observação
- Comparação lado a lado com a série automática: `deltaMm` e `ratio` **informativos**, sem alterar indicadores
- Registro rápido de manejo: adubação, pulverização, irrigação, colheita e outro (data, produto, observação)
- Histórico por talhão com isolamento por propriedade e auditoria das ações

## 4. Fontes de dados

| Fonte | Uso | Autenticação |
|---|---|---|
| NASA POWER API | série histórica diária | nenhuma |
| OpenWeather (forecast 5d/3h) | previsão | chave de API |
| Nominatim (OpenStreetMap) | endereço → coordenadas | User-Agent |

## 5. Arquitetura

```
Angular (Leaflet + Chart.js)
        ↓ REST + JWT
Spring Boot (Security, Scheduler, RestClient, Services)
   ↓          ↓            ↓            ↓
Postgres  NASA POWER  OpenWeather  Nominatim
```

## 6. Segurança

- JWT + refresh token rotacionado
- RBAC com `@PreAuthorize`
- Isolamento por propriedade em todas as consultas
- Audit log de ações sensíveis
- CORS restrito ao front

## 7. Fora do MVP (fase 2)

- Sensores IoT de umidade do solo
- Notificação por e-mail/push
- Relatórios PDF/CSV e comparação entre safras
- Estimativa de produtividade
