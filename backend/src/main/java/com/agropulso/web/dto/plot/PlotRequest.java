package com.agropulso.web.dto.plot;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PlotRequest(
        @NotBlank @Size(max = 120) String name,
        BigDecimal areaHa,
        BigDecimal latitude,
        BigDecimal longitude,
        UUID cropId,
        LocalDate plantingDate
) {}
