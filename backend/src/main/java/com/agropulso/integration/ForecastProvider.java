package com.agropulso.integration;

import com.agropulso.integration.model.ForecastPoint;

import java.math.BigDecimal;
import java.util.List;

/**
 * Abstracao da fonte de previsao. Permite trocar o mock por um provedor real
 * (OpenWeather) sem alterar as regras de negocio de indicadores e alertas.
 */
public interface ForecastProvider {

    /** Nome da fonte (para auditoria/debug). */
    String source();

    /** Previsao horaria/diaria para as coordenadas. */
    List<ForecastPoint> forecast(BigDecimal latitude, BigDecimal longitude);
}
