package com.agropulso.service;

import com.agropulso.domain.entity.Alert;
import com.agropulso.domain.entity.AlertRule;
import com.agropulso.domain.entity.Indicator;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.enums.AlertStatus;
import com.agropulso.domain.enums.AlertType;
import com.agropulso.domain.repository.AlertRepository;
import com.agropulso.domain.repository.AlertRuleRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.alert.AlertResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final AlertRuleRepository alertRuleRepository;
    private final PlotRepository plotRepository;
    private final PropertyRepository propertyRepository;
    private final CurrentUser currentUser;
    private final AuditService audit;

    /**
     * Avalia as regras com foco em PREVISAO: o valor comparado é o risco que se
     * aproxima, não o que já aconteceu. Assim o produtor antecipa a seca/calor/chuva.
     */
    @Transactional
    public void evaluate(UUID plotId, Indicator indicator) {
        for (AlertRule rule : alertRuleRepository.findByPlotIdAndEnabledTrue(plotId)) {
            BigDecimal projected = projectedValue(rule.getType(), indicator);
            if (projected != null && projected.compareTo(rule.getThresholdValue()) >= 0) {
                createAlert(plotId, rule, projected, indicator.getStageName());
            }
        }
    }

    /** Valor prospectivo usado na regra (previsão primeiro, histórico como fallback). */
    private BigDecimal projectedValue(AlertType type, Indicator i) {
        return switch (type) {
            case HEAT_STRESS -> i.getForecastTempMax() != null
                    ? i.getForecastTempMax() : decimal(i.getHeatStressDays());
            case COLD_STRESS -> i.getForecastTempMin() != null
                    ? i.getForecastTempMin() : decimal(i.getColdStressDays());
            case DRY_SPELL -> i.getForecastDryDays() != null
                    ? BigDecimal.valueOf(i.getForecastDryDays()) : decimal(i.getDryDays());
            case HEAVY_RAIN -> i.getForecastRain7dMm() == null
                    ? BigDecimal.ZERO : i.getForecastRain7dMm();
        };
    }

    private void createAlert(UUID plotId, AlertRule rule, BigDecimal projected, String stageName) {
        LocalDate today = LocalDate.now();
        if (alertRepository.findByPlotIdAndTypeAndAlertDate(plotId, rule.getType(), today).isPresent()) return;

        alertRepository.save(Alert.builder()
                .plotId(plotId)
                .ruleId(rule.getId())
                .type(rule.getType())
                .severity(rule.getSeverity())
                .title(title(rule.getType()))
                .message(message(rule.getType(), projected, stageName))
                .alertDate(today)
                .status(AlertStatus.OPEN)
                .build());
    }

    /** Lista historica por status. "ALL" (ou ausencia) traz todos os statuses do usuario. */
    @Transactional(readOnly = true)
    public List<AlertResponse> listForUser(String status) {
        List<UUID> plotIds = accessiblePlotIds();
        if (plotIds.isEmpty()) return List.of();

        List<Alert> alerts;
        if (status == null || status.equalsIgnoreCase("ALL")) {
            alerts = alertRepository.findByPlotIdInOrderByAlertDateDesc(plotIds);
        } else {
            AlertStatus parsed;
            try {
                parsed = AlertStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status invalido: " + status);
            }
            alerts = alertRepository.findByPlotIdInAndStatusOrderByAlertDateDesc(plotIds, parsed);
        }
        return alerts.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AlertResponse updateStatus(UUID alertId, AlertStatus status, String resolutionNote) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status obrigatorio");
        }
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alerta nao encontrado"));
        Plot plot = plotRepository.findById(alert.getPlotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talhao nao encontrado"));
        propertyRepository.findAccessibleById(plot.getPropertyId(), currentUser.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriedade nao encontrada"));

        if (alert.getStatus() == status) return toResponse(alert); // idempotente
        if (!alert.getStatus().canTransitionTo(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Transicao de status invalida: " + alert.getStatus() + " -> " + status);
        }

        if (status == AlertStatus.RESOLVED) {
            String note = resolutionNote == null ? null : resolutionNote.trim();
            if (note != null && note.length() > 240) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Observacao muito longa (maximo 240 caracteres)");
            }
            alert.setResolutionNote(note == null || note.isEmpty() ? null : note);
            alert.setResolvedBy(currentUser.id());
            alert.setResolvedAt(Instant.now());
        } else if (status == AlertStatus.OPEN) {
            // reabertura: limpa o registro da resolucao anterior
            alert.setResolutionNote(null);
            alert.setResolvedBy(null);
            alert.setResolvedAt(null);
        }

        alert.setStatus(status);
        Alert saved = alertRepository.save(alert);
        audit.record("UPDATE_ALERT_STATUS", "ALERT", alertId.toString());
        return toResponse(saved);
    }

    private List<UUID> accessiblePlotIds() {
        List<UUID> propertyIds = propertyRepository.findAllAccessible(currentUser.id())
                .stream().map(Property::getId).toList();
        return plotRepository.findByPropertyIdIn(propertyIds).stream().map(Plot::getId).toList();
    }

    private AlertResponse toResponse(Alert alert) {
        String plotName = plotRepository.findById(alert.getPlotId()).map(Plot::getName).orElse(null);
        return new AlertResponse(alert.getId(), alert.getPlotId(), plotName, alert.getType().name(),
                alert.getSeverity().name(), alert.getTitle(), alert.getMessage(),
                alert.getAlertDate(), alert.getStatus().name(), alert.getResolutionNote(),
                alert.getResolvedBy(), alert.getResolvedAt());
    }

    private BigDecimal decimal(Integer value) {
        return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
    }

    private String title(AlertType type) {
        return switch (type) {
            case HEAT_STRESS -> "Calor extremo previsto";
            case COLD_STRESS -> "Risco de geada previsto";
            case DRY_SPELL -> "Seca prevista";
            case HEAVY_RAIN -> "Chuva forte prevista";
        };
    }

    private String message(AlertType type, BigDecimal projected, String stageName) {
        String v = projected.toPlainString();
        String fase = stageName == null || stageName.isBlank() ? "" : " (fase: " + stageName + ")";
        return switch (type) {
            case HEAT_STRESS -> "Previsao de temperatura maxima de " + v +
                    " C nos proximos dias, acima do limite da cultura. Considere protecao ou irrigacao." + fase;
            case COLD_STRESS -> "Previsao de temperatura minima de " + v +
                    " C nos proximos dias. Risco de geada - proteja a lavoura." + fase;
            case DRY_SPELL -> "Previsao de " + v +
                    " dias consecutivos sem chuva significativa. Antecipe a irrigacao." + fase;
            case HEAVY_RAIN -> "Previsao de " + v +
                    " mm de chuva nos proximos 7 dias. Prepare a drenagem e evite manejo no periodo." + fase;
        };
    }
}
