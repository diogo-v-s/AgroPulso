package com.agropulso.web.dto.fielddiary;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RainReadingRequest(
        @NotNull(message = "Data e obrigatoria") LocalDate date,
        @NotNull(message = "Leitura em mm e obrigatoria")
        @DecimalMin(value = "0", message = "Leitura nao pode ser negativa") BigDecimal rainMm,
        @Size(max = 240, message = "Observacao muito longa") String note
) {}
