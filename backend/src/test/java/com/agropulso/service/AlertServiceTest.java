package com.agropulso.service;

import com.agropulso.domain.entity.Alert;
import com.agropulso.domain.entity.AlertRule;
import com.agropulso.domain.entity.Indicator;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.enums.AlertStatus;
import com.agropulso.domain.enums.AlertType;
import com.agropulso.domain.enums.Severity;
import com.agropulso.domain.repository.AlertRepository;
import com.agropulso.domain.repository.AlertRuleRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.alert.AlertResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock AlertRepository alertRepository;
    @Mock AlertRuleRepository alertRuleRepository;
    @Mock PlotRepository plotRepository;
    @Mock PropertyRepository propertyRepository;
    @Mock CurrentUser currentUser;
    @Mock AuditService audit;

    @InjectMocks AlertService service;

    private final UUID plotId = UUID.randomUUID();

    private void mockAcesso() {
        UUID userId = UUID.randomUUID();
        Plot plot = Plot.builder().id(plotId).propertyId(UUID.randomUUID()).name("Talhao A").build();
        when(currentUser.id()).thenReturn(userId);
        when(plotRepository.findById(plotId)).thenReturn(Optional.of(plot));
        when(propertyRepository.findAccessibleById(plot.getPropertyId(), userId))
                .thenReturn(Optional.of(Property.builder().id(plot.getPropertyId()).build()));
    }

    @Test
    void alertaDeCalorUsaTemperaturaPrevistaNaoDiasHistoricos() {
        AlertRule rule = rule(AlertType.HEAT_STRESS, "35");
        when(alertRuleRepository.findByPlotIdAndEnabledTrue(plotId)).thenReturn(List.of(rule));
        when(alertRepository.findByPlotIdAndTypeAndAlertDate(any(), any(), any())).thenReturn(Optional.empty());

        Indicator ind = indicator();
        ind.setHeatStressDays(0);                       // historico: zero dias de calor
        ind.setForecastTempMax(BigDecimal.valueOf(38));  // previsao: 38 C acima do limite

        service.evaluate(plotId, ind);

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(captor.capture());
        Alert saved = captor.getValue();
        assertThat(saved.getType()).isEqualTo(AlertType.HEAT_STRESS);
        assertThat(saved.getTitle()).contains("previsto");
        assertThat(saved.getMessage()).contains("38");
        assertThat(saved.getStatus()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    void alertaDeSecaUsaDiasSecosPrevistos() {
        when(alertRuleRepository.findByPlotIdAndEnabledTrue(plotId))
                .thenReturn(List.of(rule(AlertType.DRY_SPELL, "5")));
        when(alertRepository.findByPlotIdAndTypeAndAlertDate(any(), any(), any())).thenReturn(Optional.empty());

        Indicator ind = indicator();
        ind.setDryDays(1);                        // historico: 1 dia seco (abaixo do limite)
        ind.setForecastDryDays(6);                // previsao: 6 dias secos (acima)

        service.evaluate(plotId, ind);

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(captor.capture());
        assertThat(captor.getValue().getMessage()).contains("6 dias");
        assertThat(captor.getValue().getTitle()).isEqualTo("Seca prevista");
    }

    @Test
    void alertaDeChuvaForteUsaPrevisaoDeSeteDias() {
        when(alertRuleRepository.findByPlotIdAndEnabledTrue(plotId))
                .thenReturn(List.of(rule(AlertType.HEAVY_RAIN, "100")));
        when(alertRepository.findByPlotIdAndTypeAndAlertDate(any(), any(), any())).thenReturn(Optional.empty());

        Indicator ind = indicator();
        ind.setForecastRain7dMm(BigDecimal.valueOf(120));

        service.evaluate(plotId, ind);

        verify(alertRepository).save(argThat(a -> a.getMessage().contains("120")));
    }

    @Test
    void naoCriaAlertaQuandoPrevisaoEstaAbaixoDoLimite() {
        when(alertRuleRepository.findByPlotIdAndEnabledTrue(plotId))
                .thenReturn(List.of(rule(AlertType.HEAT_STRESS, "35")));

        Indicator ind = indicator();
        ind.setForecastTempMax(BigDecimal.valueOf(30));

        service.evaluate(plotId, ind);

        verify(alertRepository, never()).save(any());
    }

    @Test
    void naoDuplicaAlertaParaMesmoTalhaoTipoEData() {
        when(alertRuleRepository.findByPlotIdAndEnabledTrue(plotId))
                .thenReturn(List.of(rule(AlertType.HEAT_STRESS, "35")));
        when(alertRepository.findByPlotIdAndTypeAndAlertDate(any(), any(), any()))
                .thenReturn(Optional.of(Alert.builder().id(UUID.randomUUID()).build()));

        Indicator ind = indicator();
        ind.setForecastTempMax(BigDecimal.valueOf(40));

        service.evaluate(plotId, ind);

        verify(alertRepository, never()).save(any());
    }

    @Test
    void resolverRegistraObservacaoQuemEQuando() {
        mockAcesso();
        UUID userId = currentUser.id();
        Alert alert = alert(AlertStatus.OPEN);
        when(alertRepository.findById(alert.getId())).thenReturn(Optional.of(alert));
        when(alertRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        AlertResponse result = service.updateStatus(alert.getId(), AlertStatus.RESOLVED, "  Irrigacao acionada  ");

        assertThat(result.status()).isEqualTo("RESOLVED");
        assertThat(result.resolutionNote()).isEqualTo("Irrigacao acionada");
        assertThat(result.resolvedBy()).isEqualTo(userId);
        assertThat(result.resolvedAt()).isNotNull();
        verify(audit).record("UPDATE_ALERT_STATUS", "ALERT", alert.getId().toString());
    }

    @Test
    void podeIrDiretoDeAbertoParaResolvidoSemObservacao() {
        mockAcesso();
        Alert alert = alert(AlertStatus.OPEN);
        when(alertRepository.findById(alert.getId())).thenReturn(Optional.of(alert));
        when(alertRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        AlertResponse result = service.updateStatus(alert.getId(), AlertStatus.RESOLVED, null);

        assertThat(result.status()).isEqualTo("RESOLVED");
        assertThat(result.resolutionNote()).isNull();
    }

    @Test
    void rejeitaTransicaoInvalida() {
        mockAcesso();
        Alert alert = alert(AlertStatus.RESOLVED);
        when(alertRepository.findById(alert.getId())).thenReturn(Optional.of(alert));

        assertThatThrownBy(() -> service.updateStatus(alert.getId(), AlertStatus.ACKNOWLEDGED, null))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Transicao de status invalida");
        verify(alertRepository, never()).save(any());
    }

    @Test
    void reaberturaLimpaRegistroDaResolucao() {
        mockAcesso();
        Alert alert = alert(AlertStatus.RESOLVED);
        alert.setResolutionNote("Vistoria realizada");
        alert.setResolvedAt(Instant.now());
        when(alertRepository.findById(alert.getId())).thenReturn(Optional.of(alert));
        when(alertRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        AlertResponse result = service.updateStatus(alert.getId(), AlertStatus.OPEN, null);

        assertThat(result.status()).isEqualTo("OPEN");
        assertThat(result.resolutionNote()).isNull();
        assertThat(result.resolvedAt()).isNull();
        assertThat(result.resolvedBy()).isNull();
    }

    @Test
    void statusIgualENaoOp() {
        mockAcesso();
        Alert alert = alert(AlertStatus.ACKNOWLEDGED);
        when(alertRepository.findById(alert.getId())).thenReturn(Optional.of(alert));

        AlertResponse result = service.updateStatus(alert.getId(), AlertStatus.ACKNOWLEDGED, null);

        assertThat(result.status()).isEqualTo("ACKNOWLEDGED");
        verify(alertRepository, never()).save(any());
    }

    @Test
    void listagemComStatusAllTrazHistoricoCompleto() {
        UUID userId = UUID.randomUUID();
        Plot plot = Plot.builder().id(plotId).propertyId(UUID.randomUUID()).name("Talhao A").build();
        when(currentUser.id()).thenReturn(userId);
        when(propertyRepository.findAllAccessible(userId))
                .thenReturn(List.of(Property.builder().id(plot.getPropertyId()).build()));
        when(plotRepository.findByPropertyIdIn(any())).thenReturn(List.of(plot));
        when(alertRepository.findByPlotIdInOrderByAlertDateDesc(any()))
                .thenReturn(List.of(alert(AlertStatus.OPEN), alert(AlertStatus.RESOLVED)));
        when(plotRepository.findById(plotId)).thenReturn(Optional.of(plot));

        assertThat(service.listForUser("ALL")).hasSize(2);
        verify(alertRepository, never()).findByPlotIdInAndStatusOrderByAlertDateDesc(any(), any());
    }

    @Test
    void mensagemDoAlertaIncluiFaseFenologica() {
        when(alertRuleRepository.findByPlotIdAndEnabledTrue(plotId))
                .thenReturn(List.of(rule(AlertType.HEAT_STRESS, "35")));
        when(alertRepository.findByPlotIdAndTypeAndAlertDate(any(), any(), any())).thenReturn(Optional.empty());

        Indicator ind = indicator();
        ind.setForecastTempMax(BigDecimal.valueOf(38));
        ind.setStageName("Floração");
        service.evaluate(plotId, ind);

        verify(alertRepository).save(argThat(a -> a.getMessage().contains("fase: Floração")));
    }

    private Alert alert(AlertStatus status) {
        return Alert.builder().id(UUID.randomUUID()).plotId(plotId).type(AlertType.DRY_SPELL)
                .severity(Severity.WARNING).title("Seca prevista").message("Antecipe a irrigacao")
                .alertDate(java.time.LocalDate.now()).status(status).build();
    }

    private AlertRule rule(AlertType type, String threshold) {
        return AlertRule.builder().id(UUID.randomUUID()).plotId(plotId).type(type)
                .thresholdValue(new BigDecimal(threshold)).severity(Severity.CRITICAL).enabled(true).build();
    }

    private Indicator indicator() {
        return Indicator.builder().plotId(plotId).status(com.agropulso.domain.enums.IndicatorStatus.OK).build();
    }
}
