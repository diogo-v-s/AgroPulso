package com.agropulso.web.dto.indicator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record IndicatorResponse(
        UUID plotId,
        LocalDate calculatedDate,
        BigDecimal gddAccumulated,
        Integer heatStressDays,
        Integer coldStressDays,
        BigDecimal rain14dMm,
        BigDecimal rain30dMm,
        Integer dryDays,
        BigDecimal forecastRain7dMm,
        BigDecimal forecastTempMax,
        BigDecimal forecastTempMin,
        Integer forecastDryDays,
        BigDecimal forecastHumidity,
        String status,
        String stageCode,
        String stageName,
        String nextStageName,
        BigDecimal gddToNextStage
) {}
