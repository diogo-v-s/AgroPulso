package com.agropulso.service;

import com.agropulso.config.SprayThresholds;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.enums.SprayClassification;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.integration.ForecastProvider;
import com.agropulso.integration.model.ForecastPoint;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.spray.SprayWindowResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Cruza vento, umidade, temperatura e probabilidade de chuva da previsao para classificar
 * janelas de aplicacao. A classificacao e uma RECOMENDACAO: o produtor decide, e os
 * limites sao configuraveis por porque produto/cultura/regiao mudam o risco.
 */
@Service
@RequiredArgsConstructor
public class SprayWindowService {

    private static final BigDecimal HOURS_PER_POINT = BigDecimal.valueOf(3);

    private final ForecastProvider forecastProvider;
    private final PlotRepository plotRepository;
    private final PropertyRepository propertyRepository;
    private final CurrentUser currentUser;
    private final SprayThresholds thresholds;

    @Transactional(readOnly = true)
    public SprayWindowResponse evaluate(UUID plotId) {
        Plot plot = plotRepository.findById(plotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talhao nao encontrado"));
        propertyRepository.findAccessibleById(plot.getPropertyId(), currentUser.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriedade nao encontrada"));

        List<ForecastPoint> points = (plot.getLatitude() != null && plot.getLongitude() != null)
                ? forecastProvider.forecast(plot.getLatitude(), plot.getLongitude())
                : List.of();

        String source = forecastProvider.source();
        boolean demo = !"OPENWEATHER".equalsIgnoreCase(source);
        List<SprayWindowResponse.Window> windows = points.stream().map(this::classify).toList();

        return new SprayWindowResponse(plot.getId(), plot.getName(), source, demo,
                new SprayWindowResponse.Thresholds(
                        thresholds.getWindMinMs(), thresholds.getWindMaxMs(),
                        thresholds.getHumidityMinPct(), thresholds.getHumidityMaxPct(),
                        thresholds.getTempMaxC(), thresholds.getRainProbabilityMaxPct(),
                        thresholds.getRainMmMax()),
                windows);
    }

    private SprayWindowResponse.Window classify(ForecastPoint point) {
        List<String> unfavorable = new ArrayList<>();
        List<String> attention = new ArrayList<>();

        // Desfavoravel: risco forte de deriva, lavagem ou evaporacao
        if (has(point.windSpeedMs()) && gt(point.windSpeedMs(), thresholds.getWindMaxMs())) {
            unfavorable.add("Vento " + txt(point.windSpeedMs()) + " m/s acima de "
                    + txt(thresholds.getWindMaxMs()) + " (deriva)");
        }
        if (has(point.rainProbabilityPct())
                && gte(point.rainProbabilityPct(), thresholds.getSevereRainProbabilityPct())) {
            unfavorable.add("Probabilidade de chuva " + txt(point.rainProbabilityPct())
                    + "% (lavagem do produto)");
        }
        if (has(point.rainMm()) && gt(point.rainMm(), thresholds.getRainMmMax())) {
            unfavorable.add("Chuva prevista " + txt(point.rainMm()) + " mm no periodo");
        }
        if (has(point.temp()) && gte(point.temp(),
                thresholds.getTempMaxC().add(thresholds.getSevereTempMarginC()))) {
            unfavorable.add("Temperatura " + txt(point.temp()) + " °C muito alta (evaporacao)");
        }
        if (has(point.humidity()) && lt(point.humidity(),
                thresholds.getHumidityMinPct().subtract(thresholds.getSevereHumidityMarginPct()))) {
            unfavorable.add("Umidade " + txt(point.humidity()) + "% muito baixa (evaporacao)");
        }

        // Atencao: risco moderado ou dados insuficientes para afirmar que a janela e ideal
        if (point.windSpeedMs() == null || point.rainProbabilityPct() == null) {
            attention.add("Vento ou probabilidade de chuva indisponivel na previsao");
        } else if (lt(point.windSpeedMs(), thresholds.getWindMinMs())) {
            attention.add("Vento " + txt(point.windSpeedMs()) + " m/s muito calmo (inversao termica)");
        }
        if (has(point.humidity())) {
            if (lt(point.humidity(), thresholds.getHumidityMinPct())) {
                attention.add("Umidade " + txt(point.humidity()) + "% abaixo de "
                        + txt(thresholds.getHumidityMinPct()) + "% (evaporacao)");
            } else if (gt(point.humidity(), thresholds.getHumidityMaxPct())) {
                attention.add("Umidade " + txt(point.humidity()) + "% acima de "
                        + txt(thresholds.getHumidityMaxPct()) + "%");
            }
        }
        if (has(point.temp()) && gt(point.temp(), thresholds.getTempMaxC())) {
            attention.add("Temperatura " + txt(point.temp()) + " °C acima de "
                    + txt(thresholds.getTempMaxC()) + " °C");
        }
        if (has(point.rainProbabilityPct()) && gt(point.rainProbabilityPct(),
                thresholds.getRainProbabilityMaxPct())) {
            attention.add("Probabilidade de chuva " + txt(point.rainProbabilityPct()) + "%");
        }

        SprayClassification classification = !unfavorable.isEmpty() ? SprayClassification.UNFAVORABLE
                : !attention.isEmpty() ? SprayClassification.ATTENTION
                : SprayClassification.IDEAL;
        List<String> reasons = !unfavorable.isEmpty() ? unfavorable : attention;

        return new SprayWindowResponse.Window(
                point.time(), point.time().plusHours(HOURS_PER_POINT.longValue()),
                point.temp(), point.humidity(), point.windSpeedMs(), point.rainProbabilityPct(),
                point.rainMm(), classification, reasons);
    }

    private boolean has(BigDecimal value) { return value != null; }
    private boolean gt(BigDecimal value, BigDecimal limit) { return value.compareTo(limit) > 0; }
    private boolean gte(BigDecimal value, BigDecimal limit) { return value.compareTo(limit) >= 0; }
    private boolean lt(BigDecimal value, BigDecimal limit) { return value.compareTo(limit) < 0; }
    private String txt(BigDecimal value) { return value == null ? "—" : value.stripTrailingZeros().toPlainString(); }
}
