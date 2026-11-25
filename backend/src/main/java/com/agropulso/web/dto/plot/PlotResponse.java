package com.agropulso.web.dto.plot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PlotResponse(
        UUID id,
        UUID propertyId,
        String name,
        BigDecimal areaHa,
        BigDecimal latitude,
        BigDecimal longitude,
        UUID cropId,
        String cropName,
        LocalDate plantingDate
) {}
