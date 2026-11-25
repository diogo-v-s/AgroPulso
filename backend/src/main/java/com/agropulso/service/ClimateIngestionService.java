package com.agropulso.service;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.Indicator;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.integration.NasaPowerClient;
import com.agropulso.integration.OpenWeatherClient;
import com.agropulso.integration.model.DailyClimate;
import com.agropulso.integration.model.ForecastPoint;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClimateIngestionService {

    private final PlotRepository plotRepository;
    private final ClimateReadingRepository readingRepository;
    private final NasaPowerClient nasaPowerClient;
    private final OpenWeatherClient openWeatherClient;
    private final IndicatorService indicatorService;
    private final AlertService alertService;
    private final TransactionTemplate transactionTemplate;

    public void ingestHistoryForAll() {
        for (Plot plot : plotRepository.findAll()) {
            try {
                transactionTemplate.executeWithoutResult(status -> ingestHistory(plot));
            } catch (Exception e) {
                log.error("Falha na ingestao historica do talhao {}: {}", plot.getId(), e.getMessage());
            }
        }
    }

    public void ingestForecastForAll() {
        for (Plot plot : plotRepository.findAll()) {
            try {
                transactionTemplate.executeWithoutResult(status -> ingestForecast(plot));
            } catch (Exception e) {
                log.error("Falha na ingestao de previsao do talhao {}: {}", plot.getId(), e.getMessage());
            }
        }
    }

    private void ingestHistory(Plot plot) {
        if (plot.getLatitude() == null || plot.getLongitude() == null) return;
        LocalDate today = LocalDate.now();
        LocalDate from = plot.getPlantingDate() != null ? plot.getPlantingDate() : today.minusDays(90);

        List<DailyClimate> data = nasaPowerClient.fetchHistory(
                plot.getLatitude(), plot.getLongitude(), from, today);
        for (DailyClimate day : data) {
            saveReading(plot.getId(), ClimateSource.NASA_POWER, day.date(),
                    day.tempAvg(), day.tempMax(), day.tempMin(),
                    day.precipitationMm(), day.solarRadiationMj(), null);
        }
        recalculate(plot);
    }

    private void ingestForecast(Plot plot) {
        if (plot.getLatitude() == null || plot.getLongitude() == null) return;

        List<ForecastPoint> points = openWeatherClient.forecast(plot.getLatitude(), plot.getLongitude());
        if (points.isEmpty()) return;

        Map<LocalDate, List<ForecastPoint>> byDate = points.stream()
                .collect(Collectors.groupingBy(p -> p.time().toLocalDate()));
        for (Map.Entry<LocalDate, List<ForecastPoint>> entry : byDate.entrySet()) {
            BigDecimal avgTemp = entry.getValue().stream()
                    .map(ForecastPoint::temp).filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(entry.getValue().size()), 2, java.math.RoundingMode.HALF_UP);
            BigDecimal totalRain = entry.getValue().stream()
                    .map(ForecastPoint::rainMm).filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avgHumidity = entry.getValue().stream()
                    .map(ForecastPoint::humidity).filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(entry.getValue().size()), 2, java.math.RoundingMode.HALF_UP);
            saveReading(plot.getId(), ClimateSource.OPENWEATHER, entry.getKey(),
                    avgTemp, null, null, totalRain, null, avgHumidity);
        }
        recalculate(plot);
    }

    private void saveReading(UUID plotId, ClimateSource source, LocalDate date,
                             BigDecimal tempAvg, BigDecimal tempMax, BigDecimal tempMin,
                             BigDecimal precipitation, BigDecimal solar, BigDecimal humidity) {
        ClimateReading reading = readingRepository
                .findByPlotIdAndSourceAndReadingDate(plotId, source, date)
                .orElseGet(() -> ClimateReading.builder().plotId(plotId).source(source).readingDate(date).build());
        reading.setTempAvg(tempAvg);
        reading.setTempMax(tempMax);
        reading.setTempMin(tempMin);
        reading.setPrecipitationMm(precipitation);
        reading.setSolarRadiationMj(solar);
        reading.setHumidityPct(humidity);
        readingRepository.save(reading);
    }

    private void recalculate(Plot plot) {
        Indicator indicator = indicatorService.recalculate(plot.getId(), plot);
        if (indicator != null) {
            alertService.evaluate(plot.getId(), indicator);
        }
    }
}
