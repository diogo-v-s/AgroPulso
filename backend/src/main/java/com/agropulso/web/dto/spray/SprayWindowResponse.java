package com.agropulso.web.dto.spray;

import com.agropulso.domain.enums.SprayClassification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Janelas de aplicacao classificadas para um talhao. Recomendacao, nao bloqueio operacional. */
public record SprayWindowResponse(
        UUID plotId,
        String plotName,
        String source,
        boolean demo,
        Thresholds thresholds,
        List<Window> windows
) {
    public record Thresholds(
            BigDecimal windMinMs,
            BigDecimal windMaxMs,
            BigDecimal humidityMinPct,
            BigDecimal humidityMaxPct,
            BigDecimal tempMaxC,
            BigDecimal rainProbabilityMaxPct,
            BigDecimal rainMmMax
    ) {}

    public record Window(
            LocalDateTime start,
            LocalDateTime end,
            BigDecimal tempC,
            BigDecimal humidityPct,
            BigDecimal windSpeedMs,
            BigDecimal rainProbabilityPct,
            BigDecimal rainMm,
            SprayClassification classification,
            List<String> reasons
    ) {}
}
