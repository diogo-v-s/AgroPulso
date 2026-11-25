package com.agropulso.web.dto.plot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Serie diaria de chuva de um talhao para comparacao no dashboard. */
public record RainSeriesResponse(
        UUID plotId,
        String plotName,
        List<DailyRain> days
) {
    /** rainMm nulo significa que nao ha leitura para o dia (nao e zero). */
    public record DailyRain(LocalDate date, BigDecimal rainMm) {}
}
