package com.agropulso.integration.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ForecastPoint(
        LocalDateTime time,
        BigDecimal temp,
        BigDecimal humidity,
        BigDecimal rainMm,
        BigDecimal windSpeedMs,
        BigDecimal rainProbabilityPct
) {
    /** Construtor legado para chamadores que nao informam vento/probabilidade. */
    public ForecastPoint(LocalDateTime time, BigDecimal temp, BigDecimal humidity, BigDecimal rainMm) {
        this(time, temp, humidity, rainMm, null, null);
    }
}
