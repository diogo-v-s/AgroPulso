package com.agropulso.web.dto.fielddiary;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Comparacao lado a lado da leitura manual com a serie automatica do mesmo dia. */
public record RainComparison(
        LocalDate date,
        BigDecimal manualMm,
        BigDecimal automaticMm,
        BigDecimal deltaMm
) {}
