package com.agropulso.web.dto.dashboard;

import java.math.BigDecimal;
import java.util.UUID;

/** Dados minimos para o mapa do dashboard, sem chamadas adicionais do frontend. */
public record PlotMapPoint(
        UUID plotId,
        String name,
        String propertyName,
        BigDecimal latitude,
        BigDecimal longitude,
        String status
) {}
