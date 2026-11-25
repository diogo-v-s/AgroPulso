package com.agropulso.service;

import com.agropulso.domain.entity.AlertRule;
import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.enums.AlertType;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.enums.Severity;
import com.agropulso.domain.repository.AlertRuleRepository;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.CropRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.indicator.IndicatorResponse;
import com.agropulso.web.dto.plot.PlotRequest;
import com.agropulso.web.dto.plot.PlotResponse;
import com.agropulso.web.dto.plot.RainSeriesResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlotService {

    private final PlotRepository plotRepository;
    private final PropertyRepository propertyRepository;
    private final CropRepository cropRepository;
    private final ClimateReadingRepository readingRepository;
    private final AlertRuleRepository alertRuleRepository;
    private final CurrentUser currentUser;
    private final AuditService audit;
    private final com.agropulso.integration.ForecastProvider forecastProvider;
    private final IndicatorService indicatorService;

    @Transactional
    public PlotResponse create(UUID propertyId, PlotRequest request) {
        requireAccessibleProperty(propertyId);
        validateCrop(request.cropId());

        Plot plot = Plot.builder()
                .propertyId(propertyId)
                .name(request.name().trim())
                .areaHa(request.areaHa())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .cropId(request.cropId())
                .plantingDate(request.plantingDate())
                .build();
        plot = plotRepository.save(plot);
        createDefaultRules(plot.getId());

        audit.record("CREATE_PLOT", "PLOT", plot.getId().toString());
        return toResponse(plot);
    }

    @Transactional(readOnly = true)
    public List<PlotResponse> listByProperty(UUID propertyId) {
        requireAccessibleProperty(propertyId);
        return plotRepository.findByPropertyId(propertyId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PlotResponse get(UUID id) {
        return toResponse(requirePlot(id));
    }

    /** Detalhe do talhao com indicadores e previsao das SUAS coordenadas. */
    @Transactional(readOnly = true)
    public com.agropulso.web.dto.plot.PlotDetailResponse getDetail(UUID id) {
        Plot plot = requirePlot(id);
        var forecast = (plot.getLatitude() != null && plot.getLongitude() != null)
                ? forecastProvider.forecast(plot.getLatitude(), plot.getLongitude())
                : java.util.List.<com.agropulso.integration.model.ForecastPoint>of();
        var forecastDto = forecast.stream()
                .map(com.agropulso.web.dto.plot.PlotDetailResponse.ForecastPointDto::from)
                .toList();
        return new com.agropulso.web.dto.plot.PlotDetailResponse(
                toResponse(plot), indicatorService.listForPlot(id), forecastDto, forecastProvider.source());
    }

    /** Historico de indicadores com validacao de isolamento por propriedade. */
    @Transactional(readOnly = true)
    public List<IndicatorResponse> indicators(UUID id) {
        requirePlot(id);
        return indicatorService.listForPlot(id);
    }

    /** Serie diaria de chuva (NASA POWER) para comparacao entre talhoes. */
    @Transactional(readOnly = true)
    public RainSeriesResponse rainSeries(UUID id, int days) {
        Plot plot = requirePlot(id);
        int window = Math.min(Math.max(days, 1), 90);
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(window - 1L);

        Map<LocalDate, BigDecimal> rainByDate = readingRepository
                .findByPlotIdAndSourceAndReadingDateBetweenOrderByReadingDateAsc(
                        id, ClimateSource.NASA_POWER, from, today)
                .stream()
                .collect(Collectors.toMap(ClimateReading::getReadingDate,
                        r -> r.getPrecipitationMm() == null ? BigDecimal.ZERO : r.getPrecipitationMm(),
                        (a, b) -> a));

        List<RainSeriesResponse.DailyRain> series = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(today); date = date.plusDays(1)) {
            series.add(new RainSeriesResponse.DailyRain(date, rainByDate.get(date)));
        }
        return new RainSeriesResponse(plot.getId(), plot.getName(), series);
    }

    @Transactional
    public PlotResponse update(UUID id, PlotRequest request) {
        Plot plot = requirePlot(id);
        validateCrop(request.cropId());
        plot.setName(request.name().trim());
        plot.setAreaHa(request.areaHa());
        plot.setLatitude(request.latitude());
        plot.setLongitude(request.longitude());
        plot.setCropId(request.cropId());
        plot.setPlantingDate(request.plantingDate());
        plotRepository.save(plot);
        audit.record("UPDATE_PLOT", "PLOT", id.toString());
        return toResponse(plot);
    }

    @Transactional
    public void delete(UUID id) {
        requirePlot(id);
        plotRepository.deleteById(id);
        audit.record("DELETE_PLOT", "PLOT", id.toString());
    }

    private void createDefaultRules(UUID plotId) {
        // Limiares de PREVISAO: temperatura maxima (C), dias secos previstos, chuva prevista (mm)
        alertRuleRepository.saveAll(List.of(
                AlertRule.builder().plotId(plotId).type(AlertType.HEAT_STRESS)
                        .thresholdValue(BigDecimal.valueOf(35)).severity(Severity.CRITICAL).enabled(true).build(),
                AlertRule.builder().plotId(plotId).type(AlertType.DRY_SPELL)
                        .thresholdValue(BigDecimal.valueOf(5)).severity(Severity.WARNING).enabled(true).build(),
                AlertRule.builder().plotId(plotId).type(AlertType.HEAVY_RAIN)
                        .thresholdValue(BigDecimal.valueOf(100)).severity(Severity.WARNING).enabled(true).build()));
    }

    private void validateCrop(UUID cropId) {
        if (cropId != null && !cropRepository.existsById(cropId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cultura invalida");
        }
    }

    private void requireAccessibleProperty(UUID propertyId) {
        propertyRepository.findAccessibleById(propertyId, currentUser.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriedade nao encontrada"));
    }

    private Plot requirePlot(UUID id) {
        Plot plot = plotRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talhao nao encontrado"));
        requireAccessibleProperty(plot.getPropertyId());
        if (!plotRepository.findByIdAndPropertyId(id, plot.getPropertyId()).isPresent()) {
            throw new AccessDeniedException("Acesso negado ao talhao");
        }
        return plot;
    }

    private PlotResponse toResponse(Plot plot) {
        String cropName = plot.getCropId() == null ? null :
                cropRepository.findById(plot.getCropId()).map(c -> c.getName()).orElse(null);
        return new PlotResponse(plot.getId(), plot.getPropertyId(), plot.getName(), plot.getAreaHa(),
                plot.getLatitude(), plot.getLongitude(), plot.getCropId(), cropName, plot.getPlantingDate());
    }
}
