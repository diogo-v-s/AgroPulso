package com.agropulso.service;

import com.agropulso.domain.entity.Alert;
import com.agropulso.domain.entity.Indicator;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.enums.AlertStatus;
import com.agropulso.domain.repository.AlertRepository;
import com.agropulso.domain.repository.IndicatorRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.alert.AlertResponse;
import com.agropulso.web.dto.dashboard.DashboardResponse;
import com.agropulso.web.dto.dashboard.PlotMapPoint;
import com.agropulso.web.dto.indicator.IndicatorResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final PropertyRepository propertyRepository;
    private final PlotRepository plotRepository;
    private final AlertRepository alertRepository;
    private final IndicatorRepository indicatorRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public DashboardResponse summary(UUID propertyId) {
        List<Property> properties;
        if (propertyId == null) {
            properties = propertyRepository.findAllAccessible(currentUser.id());
        } else {
            Property accessible = propertyRepository.findAccessibleById(propertyId, currentUser.id())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Propriedade nao encontrada"));
            properties = List.of(accessible);
        }
        List<UUID> propertyIds = properties.stream().map(Property::getId).toList();
        List<Plot> plots = propertyIds.isEmpty() ? List.of() : plotRepository.findByPropertyIdIn(propertyIds);
        List<UUID> plotIds = plots.stream().map(Plot::getId).toList();

        List<Alert> openAlerts = plotIds.isEmpty() ? List.of() :
                alertRepository.findByPlotIdInAndStatusOrderByAlertDateDesc(plotIds, AlertStatus.OPEN);

        List<IndicatorResponse> indicators = plots.stream()
                .map(plot -> indicatorRepository.findTopByPlotIdOrderByCalculatedDateDesc(plot.getId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .map(this::toIndicator)
                .toList();

        Map<UUID, String> statusByPlot = indicators.stream()
                .collect(Collectors.toMap(IndicatorResponse::plotId, IndicatorResponse::status, (a, b) -> a));
        Map<UUID, String> propertyNames = properties.stream()
                .collect(Collectors.toMap(Property::getId, Property::getName, (a, b) -> a));

        // Coordenadas, nome e status ja vao no response: o front nao precisa buscar propriedade/talhao
        List<PlotMapPoint> mapPoints = plots.stream()
                .map(plot -> new PlotMapPoint(plot.getId(), plot.getName(),
                        propertyNames.get(plot.getPropertyId()), plot.getLatitude(), plot.getLongitude(),
                        statusByPlot.getOrDefault(plot.getId(), "OK")))
                .toList();

        List<AlertResponse> recentAlerts = openAlerts.stream()
                .limit(5)
                .map(this::toAlert)
                .toList();

        return new DashboardResponse(properties.size(), plots.size(), openAlerts.size(),
                indicators, recentAlerts, mapPoints);
    }

    private IndicatorResponse toIndicator(Indicator indicator) {
        return new IndicatorResponse(indicator.getPlotId(), indicator.getCalculatedDate(),
                indicator.getGddAccumulated(), indicator.getHeatStressDays(), indicator.getColdStressDays(),
                indicator.getRain14dMm(), indicator.getRain30dMm(), indicator.getDryDays(),
                indicator.getForecastRain7dMm(), indicator.getForecastTempMax(), indicator.getForecastTempMin(),
                indicator.getForecastDryDays(), indicator.getForecastHumidity(), indicator.getStatus().name(),
                indicator.getStageCode(), indicator.getStageName(), indicator.getNextStageName(),
                indicator.getGddToNextStage());
    }

    private AlertResponse toAlert(Alert alert) {
        String plotName = plotRepository.findById(alert.getPlotId()).map(Plot::getName).orElse(null);
        return new AlertResponse(alert.getId(), alert.getPlotId(), plotName, alert.getType().name(),
                alert.getSeverity().name(), alert.getTitle(), alert.getMessage(),
                alert.getAlertDate(), alert.getStatus().name(), alert.getResolutionNote(),
                alert.getResolvedBy(), alert.getResolvedAt());
    }
}
