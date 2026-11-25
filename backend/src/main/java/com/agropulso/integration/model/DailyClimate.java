package com.agropulso.integration.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyClimate(
        LocalDate date,
        BigDecimal tempAvg,
        BigDecimal tempMax,
        BigDecimal tempMin,
        BigDecimal precipitationMm,
        BigDecimal solarRadiationMj
) {}
