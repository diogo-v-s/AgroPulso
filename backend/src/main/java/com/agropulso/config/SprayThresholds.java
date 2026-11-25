package com.agropulso.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Limites configuraveis das janelas de aplicacao (via application.yaml / variaveis de ambiente).
 * Valores iniciais seguem recomendacoes gerais; ajustar conforme produto, cultura e regiao.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "agropulso.spray")
public class SprayThresholds {

    private BigDecimal windMinMs = new BigDecimal("0.5");
    private BigDecimal windMaxMs = new BigDecimal("5.0");
    private BigDecimal humidityMinPct = new BigDecimal("50");
    private BigDecimal humidityMaxPct = new BigDecimal("85");
    private BigDecimal tempMaxC = new BigDecimal("30");
    private BigDecimal rainProbabilityMaxPct = new BigDecimal("30");
    private BigDecimal rainMmMax = new BigDecimal("0.5");
    private BigDecimal severeRainProbabilityPct = new BigDecimal("70");
    private BigDecimal severeTempMarginC = new BigDecimal("3");
    private BigDecimal severeHumidityMarginPct = new BigDecimal("15");
}
