package com.agropulso.web.dto.fielddiary;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record FieldActivityResponse(
        UUID id,
        UUID plotId,
        LocalDate date,
        String type,
        String product,
        String note,
        UUID recordedBy,
        Instant createdAt
) {}
