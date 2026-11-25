package com.agropulso.web.dto.fielddiary;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Diario de campo de um talhao. O ratio manual/automatico e apenas informativo:
 * nao altera os indicadores nem a serie automatica.
 */
public record FieldDiaryResponse(
        UUID plotId,
        String plotName,
        int days,
        List<RainReadingResponse> readings,
        List<RainComparison> comparison,
        BigDecimal manualTotalMm,
        BigDecimal automaticTotalMm,
        BigDecimal ratio,
        List<FieldActivityResponse> activities
) {}
