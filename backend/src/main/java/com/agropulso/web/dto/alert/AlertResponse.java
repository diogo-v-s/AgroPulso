package com.agropulso.web.dto.alert;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AlertResponse(
        UUID id,
        UUID plotId,
        String plotName,
        String type,
        String severity,
        String title,
        String message,
        LocalDate alertDate,
        String status,
        String resolutionNote,
        UUID resolvedBy,
        Instant resolvedAt
) {}
