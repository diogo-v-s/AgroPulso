# Previsão proativa — AgroPulso

## Visão geral

Os alertas e o status dos talhões são **proativos**: antecipam riscos usando previsão climática, em vez de só reagir ao que já aconteceu.

```
ForecastProvider (interface)
   ├── OpenWeatherForecastProvider  ← ATIVO (PROACTIVE_ENABLED=true)
   └── MockForecastProvider         ← demo, sem chave (PROACTIVE_ENABLED=false)
```

Trocar de um para outro é só mudar `PROACTIVE_ENABLED` no `.env` — nenhuma regra de negócio muda.

## Ativação (25/11/2026)

- Chave OpenWeather validada: retorna 40 pontos de previsão (5 dias × 8 horários)
- `.env` configurado com `OPENWEATHER_API_KEY` e `PROACTIVE_ENABLED=true`
- Backend recriado: `docker compose up -d backend`
- Resultado: 36 leituras `OPENWEATHER` no banco (25–30/11), indicadores e alertas recalculados com dados reais

> Chaves novas da OpenWeather levam até ~2 horas para ativar. Se retornar 401, aguarde e teste novamente.

## Campos de previsão no indicador

| Campo | Uso |
|---|---|
| `forecastTempMax` / `forecastTempMin` | alertas de calor/geada e status do talhão |
| `forecastRain7dMm` | alerta de chuva forte e status |
| `forecastDryDays` | alerta de seca e status |
| `forecastHumidity` | contexto no detalhe do talhão |

## Regras de status (resumo)

- **CRITICAL**: calor previsto ≥ limite, ≥5 dias secos previstos, chuva prevista ≥150 mm, ou histórico grave
- **ATTENTION**: risco previsto moderado (calor perto do limite, ≥3 dias secos, chuva ≥100 mm) ou sinais históricos
- **OK**: sem risco

## Endpoints

- `GET /api/plots/{id}/detail` → talhão + indicadores + **previsão da coordenada daquele talhão** + fonte (`OPENWEATHER`/`MOCK_FORECAST`)
- Tela **Previsão** no menu lateral: lista de talhões → detalhe com gráfico e série climática

## Validação

- Endpoint `/detail` retornou `forecastSource: OPENWEATHER`, 40 pontos, temp ~24 °C, umidade ~83%
- `climate_readings`: NASA_POWER 470 + OPENWEATHER 36
- Testes: 27 unitários + 8 integração (backend) e 5 (frontend) passando
