package com.agropulso.web.dto.crop;

import java.math.BigDecimal;
import java.util.UUID;

public record CropResponse(
        UUID id,
        String name,
        BigDecimal baseTempC,
        BigDecimal maxStressTempC,
        BigDecimal minStressTempC,
        BigDecimal referenceRain14d,
        BigDecimal referenceRain30d,
        Integer cycleDays
) {}
