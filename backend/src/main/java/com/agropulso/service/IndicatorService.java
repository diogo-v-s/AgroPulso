package com.agropulso.service;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.Crop;
import com.agropulso.domain.entity.CropStage;
import com.agropulso.domain.entity.Indicator;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.enums.IndicatorStatus;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.CropRepository;
import com.agropulso.domain.repository.CropStageRepository;
import com.agropulso.domain.repository.IndicatorRepository;
import com.agropulso.integration.ForecastProvider;
import com.agropulso.integration.model.ForecastPoint;
import com.agropulso.web.dto.indicator.IndicatorResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IndicatorService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ClimateReadingRepository readingRepository;
    private final CropRepository cropRepository;
    private final CropStageRepository stageRepository;
    private final IndicatorRepository indicatorRepository;
    private final ForecastProvider forecastProvider;

    @Transactional
    public Indicator recalculate(UUID plotId, Plot plot) {
        if (plot.getCropId() == null) return null;
        Crop crop = cropRepository.findById(plot.getCropId()).orElse(null);
        if (crop == null) return null;
        List<CropStage> stages = stageRepository.findByCropIdOrderBySortOrderAsc(plot.getCropId());

        LocalDate today = LocalDate.now();

        // ---------- HISTORICO (NASA POWER): diagnóstico do que já aconteceu ----------
        List<ClimateReading> history = readingRepository
                .findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER);
        if (history.isEmpty()) return null;

        LocalDate start = plot.getPlantingDate() != null ? plot.getPlantingDate() : today.minusDays(90);
        List<ClimateReading> cropCycle = history.stream()
                .filter(r -> !r.getReadingDate().isBefore(start) && !r.getReadingDate().isAfter(today))
                .toList();

        BigDecimal gdd = ZERO;
        int heatStress = 0;
        int coldStress = 0;
        for (ClimateReading reading : cropCycle) {
            if (reading.getTempMax() != null &&
                    reading.getTempMax().compareTo(crop.getMaxStressTempC()) > 0) heatStress++;
            if (reading.getTempMin() != null &&
                    reading.getTempMin().compareTo(crop.getMinStressTempC()) < 0) coldStress++;
            BigDecimal meanTemp = dailyMeanTemp(reading);
            if (meanTemp != null) {
                BigDecimal diff = meanTemp.subtract(crop.getBaseTempC());
                if (diff.signum() > 0) gdd = gdd.add(diff);
            }
        }

        BigDecimal rain14 = sumRain(history, today.minusDays(13), today);
        BigDecimal rain30 = sumRain(history, today.minusDays(29), today);
        int dryDays = consecutiveDryDays(history, today);

        // ---------- PREVISAO: risco que se aproxima (decisão antecipada) ----------
        List<ForecastPoint> forecast = List.of();
        if (plot.getLatitude() != null && plot.getLongitude() != null) {
            forecast = forecastProvider.forecast(plot.getLatitude(), plot.getLongitude());
        }

        BigDecimal forecastRain7d = ZERO;
        BigDecimal forecastTempMax = null;
        BigDecimal forecastTempMin = null;
        int forecastDryDays = 0;
        BigDecimal forecastHumidity = null;

        if (!forecast.isEmpty()) {
            forecastRain7d = forecast.stream()
                    .map(ForecastPoint::rainMm).filter(java.util.Objects::nonNull)
                    .reduce(ZERO, BigDecimal::add);

            forecastTempMax = forecast.stream()
                    .map(ForecastPoint::temp).filter(java.util.Objects::nonNull)
                    .max(BigDecimal::compareTo).orElse(null);
            forecastTempMin = forecast.stream()
                    .map(ForecastPoint::temp).filter(java.util.Objects::nonNull)
                    .min(BigDecimal::compareTo).orElse(null);

            Map<LocalDate, BigDecimal> rainByDay = forecast.stream()
                    .collect(Collectors.groupingBy(p -> p.time().toLocalDate(),
                            Collectors.reducing(ZERO, p -> nz(p.rainMm()), BigDecimal::add)));
            forecastDryDays = (int) rainByDay.values().stream()
                    .filter(v -> v.compareTo(new BigDecimal("1")) < 0).count();

            forecastHumidity = forecast.stream()
                    .map(ForecastPoint::humidity).filter(java.util.Objects::nonNull)
                    .reduce(ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(forecast.size()), 2, java.math.RoundingMode.HALF_UP);
        }

        // Estagio fenologico estimado pela tabela de GDD da cultura
        CropStage currentStage = null;
        CropStage nextStage = null;
        for (CropStage stage : stages) {
            if (gdd.compareTo(stage.getGddStart()) >= 0) currentStage = stage;
            else { nextStage = stage; break; }
        }

        Indicator indicator = indicatorRepository.findByPlotIdAndCalculatedDate(plotId, today)
                .orElseGet(() -> Indicator.builder().plotId(plotId).calculatedDate(today).build());
        indicator.setGddAccumulated(gdd);
        indicator.setStageCode(currentStage == null ? null : currentStage.getCode());
        indicator.setStageName(currentStage == null ? null : currentStage.getName());
        indicator.setNextStageName(nextStage == null ? null : nextStage.getName());
        indicator.setGddToNextStage(nextStage == null ? null
                : nextStage.getGddStart().subtract(gdd).max(ZERO));
        indicator.setHeatStressDays(heatStress);
        indicator.setColdStressDays(coldStress);
        indicator.setRain14dMm(rain14);
        indicator.setRain30dMm(rain30);
        indicator.setDryDays(dryDays);
        indicator.setForecastRain7dMm(forecastRain7d);
        indicator.setForecastTempMax(forecastTempMax);
        indicator.setForecastTempMin(forecastTempMin);
        indicator.setForecastDryDays(forecastDryDays);
        indicator.setForecastHumidity(forecastHumidity);
        indicator.setStatus(evaluateStatus(crop, heatStress, coldStress, dryDays, rain14,
                forecastTempMax, forecastDryDays, forecastRain7d, indicator.getStageCode()));
        indicator.setCalculatedAt(Instant.now());
        return indicatorRepository.save(indicator);
    }

    @Transactional(readOnly = true)
    public List<IndicatorResponse> listForPlot(UUID plotId) {
        return indicatorRepository.findByPlotIdAndCalculatedDateBetweenOrderByCalculatedDateAsc(
                        plotId, LocalDate.now().minusDays(90), LocalDate.now().plusDays(1))
                .stream().map(this::toResponse).toList();
    }

    /**
     * Status considera histórico (diagnóstico) + previsão (risco antecipado).
     * A previsão pode elevar o status: calor extremo, seca prevista ou chuva forte
     * aproximando-se geram ATENÇÃO/CRÍTICO antes do problema se concretizar.
     */
    private IndicatorStatus evaluateStatus(Crop crop, int heat, int cold, int dry, BigDecimal rain14,
                                           BigDecimal forecastMax, int forecastDry, BigDecimal forecastRain,
                                           String stageCode) {
        BigDecimal reference = nz(crop.getReferenceRain14d());
        // Calor na floracao/enchimento tem impacto maior: antecipa CRITICO e ATENCAO
        boolean sensitive = "FLORACAO".equals(stageCode) || "ENCHIMENTO".equals(stageCode);
        BigDecimal maxStress = crop.getMaxStressTempC();

        // CRITICO: problema atual grave OU risco previsto grave
        if (heat >= 3 || (sensitive && heat >= 1) || dry >= 10
                || rain14.compareTo(reference.multiply(new BigDecimal("0.5"))) < 0
                || (forecastMax != null && forecastMax.compareTo(maxStress) >= 0)
                || (sensitive && forecastMax != null
                    && forecastMax.compareTo(maxStress.subtract(BigDecimal.valueOf(2))) >= 0)
                || forecastDry >= 5
                || forecastRain.compareTo(BigDecimal.valueOf(150)) >= 0) {
            return IndicatorStatus.CRITICAL;
        }

        // ATENCAO: sinais atuais OU risco previsto moderado
        if (heat >= 1 || cold >= 1 || dry >= 5
                || rain14.compareTo(reference.multiply(new BigDecimal("0.8"))) < 0
                || (forecastMax != null
                    && forecastMax.compareTo(maxStress.subtract(BigDecimal.valueOf(2))) >= 0)
                || (sensitive && forecastMax != null
                    && forecastMax.compareTo(maxStress.subtract(BigDecimal.valueOf(4))) >= 0)
                || forecastDry >= 3
                || forecastRain.compareTo(BigDecimal.valueOf(100)) >= 0) {
            return IndicatorStatus.ATTENTION;
        }

        return IndicatorStatus.OK;
    }

    private IndicatorResponse toResponse(Indicator i) {
        return new IndicatorResponse(i.getPlotId(), i.getCalculatedDate(), i.getGddAccumulated(),
                i.getHeatStressDays(), i.getColdStressDays(), i.getRain14dMm(), i.getRain30dMm(),
                i.getDryDays(), i.getForecastRain7dMm(), i.getForecastTempMax(), i.getForecastTempMin(),
                i.getForecastDryDays(), i.getForecastHumidity(), i.getStatus().name(),
                i.getStageCode(), i.getStageName(), i.getNextStageName(), i.getGddToNextStage());
    }

    private BigDecimal sumRain(List<ClimateReading> readings, LocalDate from, LocalDate to) {
        return readings.stream()
                .filter(r -> !r.getReadingDate().isBefore(from) && !r.getReadingDate().isAfter(to))
                .map(r -> nz(r.getPrecipitationMm()))
                .reduce(ZERO, BigDecimal::add);
    }

    private int consecutiveDryDays(List<ClimateReading> readings, LocalDate today) {
        Map<LocalDate, ClimateReading> byDate = readings.stream()
                .collect(Collectors.toMap(ClimateReading::getReadingDate, r -> r, (a, b) -> a));
        int count = 0;
        LocalDate cursor = today;
        BigDecimal threshold = BigDecimal.ONE;
        while (count < 365) {
            ClimateReading reading = byDate.get(cursor);
            BigDecimal rain = reading == null ? ZERO : nz(reading.getPrecipitationMm());
            if (rain.compareTo(threshold) < 0) { count++; cursor = cursor.minusDays(1); }
            else break;
        }
        return count;
    }

    private BigDecimal nz(BigDecimal value) { return value == null ? ZERO : value; }

    /**
     * Media diaria conforme docs/especificacao.md: (Tmax + Tmin) / 2.
     * Usa tempAvg apenas como fallback quando falta uma das temperaturas extremas.
     */
    private BigDecimal dailyMeanTemp(ClimateReading reading) {
        if (reading.getTempMax() != null && reading.getTempMin() != null) {
            return reading.getTempMax().add(reading.getTempMin())
                    .divide(BigDecimal.valueOf(2), 2, java.math.RoundingMode.HALF_UP);
        }
        return reading.getTempAvg();
    }
}
