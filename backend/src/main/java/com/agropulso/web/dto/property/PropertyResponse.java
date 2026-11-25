package com.agropulso.web.dto.property;

import java.math.BigDecimal;
import java.util.UUID;

public record PropertyResponse(
        UUID id,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String city,
        String state
) {}
