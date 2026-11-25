package com.agropulso.web.dto.plot;

import com.agropulso.integration.model.ForecastPoint;
import com.agropulso.web.dto.indicator.IndicatorResponse;
import com.agropulso.web.dto.plot.PlotResponse;

import java.time.LocalDateTime;
import java.util.List;

/** Detalhe de um talhao: dados cadastrais + indicadores + previsao DAQUELA coordenada. */
public record PlotDetailResponse(
        PlotResponse plot,
        List<IndicatorResponse> indicators,
        List<ForecastPointDto> forecast,
        String forecastSource
) {
    public record ForecastPointDto(
            LocalDateTime time,
            Double temp,
            Double humidity,
            Double rainMm,
            Double windSpeedMs,
            Double rainProbabilityPct
    ) {
        public static ForecastPointDto from(ForecastPoint p) {
            return new ForecastPointDto(p.time(), p.temp() == null ? null : p.temp().doubleValue(),
                    p.humidity() == null ? null : p.humidity().doubleValue(),
                    p.rainMm() == null ? null : p.rainMm().doubleValue(),
                    p.windSpeedMs() == null ? null : p.windSpeedMs().doubleValue(),
                    p.rainProbabilityPct() == null ? null : p.rainProbabilityPct().doubleValue());
        }
    }
}
