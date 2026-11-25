package com.agropulso.web.dto.fielddiary;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RainReadingResponse(
        UUID id,
        UUID plotId,
        LocalDate date,
        BigDecimal rainMm,
        String note,
        UUID recordedBy,
        Instant createdAt
) {}
