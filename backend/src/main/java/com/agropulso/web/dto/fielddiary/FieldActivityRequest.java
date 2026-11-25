package com.agropulso.web.dto.fielddiary;

import com.agropulso.domain.enums.FieldActivityType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record FieldActivityRequest(
        @NotNull(message = "Data e obrigatoria") LocalDate date,
        @NotNull(message = "Tipo de atividade e obrigatorio") FieldActivityType type,
        @Size(max = 120, message = "Produto muito longo") String product,
        @Size(max = 500, message = "Observacao muito longa") String note
) {}
