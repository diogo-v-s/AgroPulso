package com.agropulso.web.dto.crop;

import java.math.BigDecimal;

/** Estagio fenologico de referencia de uma cultura. */
public record CropStageResponse(
        String code,
        String name,
        BigDecimal gddStart,
        Integer sortOrder
) {}
