package com.agropulso.service;

import com.agropulso.config.SprayThresholds;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.enums.SprayClassification;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.integration.ForecastProvider;
import com.agropulso.integration.model.ForecastPoint;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.spray.SprayWindowResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SprayWindowServiceTest {

    @Mock ForecastProvider forecastProvider;
    @Mock PlotRepository plotRepository;
    @Mock PropertyRepository propertyRepository;
    @Mock CurrentUser currentUser;

    private SprayWindowService service;
    private SprayThresholds thresholds;
    private final UUID plotId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        thresholds = new SprayThresholds();
        service = new SprayWindowService(forecastProvider, plotRepository, propertyRepository,
                currentUser, thresholds);
    }

    private void mockAccess() {
        UUID userId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        when(currentUser.id()).thenReturn(userId);
        when(plotRepository.findById(plotId)).thenReturn(Optional.of(Plot.builder()
                .id(plotId).propertyId(propertyId).name("Talhao A")
                .latitude(BigDecimal.valueOf(-23.3)).longitude(BigDecimal.valueOf(-51.1)).build()));
        when(propertyRepository.findAccessibleById(propertyId, userId))
                .thenReturn(Optional.of(Property.builder().id(propertyId).build()));
        when(forecastProvider.source()).thenReturn("MOCK_FORECAST");
    }

    private SprayWindowResponse evaluate(ForecastPoint point) {
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of(point));
        return service.evaluate(plotId);
    }

    private ForecastPoint point(double temp, double humidity, double rain, double wind, Number pop) {
        return new ForecastPoint(LocalDate.now().atTime(12, 0), BigDecimal.valueOf(temp),
                BigDecimal.valueOf(humidity), BigDecimal.valueOf(rain), BigDecimal.valueOf(wind),
                pop == null ? null : BigDecimal.valueOf(pop.doubleValue()));
    }

    @Test
    void janelaIdealQuandoTodasAsVariaveisEstaoNoLimite() {
        mockAccess();
        SprayWindowResponse result = evaluate(point(25, 65, 0, 3, 10));

        SprayWindowResponse.Window window = result.windows().get(0);
        assertThat(window.classification()).isEqualTo(SprayClassification.IDEAL);
        assertThat(window.reasons()).isEmpty();
        assertThat(window.end()).isEqualTo(window.start().plusHours(3));
    }

    @Test
    void umidadeBaixaGeraAtencaoPorEvaporacao() {
        mockAccess();
        SprayWindowResponse result = evaluate(point(25, 45, 0, 3, 10));

        assertThat(result.windows().get(0).classification()).isEqualTo(SprayClassification.ATTENTION);
        assertThat(result.windows().get(0).reasons().get(0)).contains("Umidade");
    }

    @Test
    void ventoAcimaDoLimiteGeraDesfavoravelPorDeriva() {
        mockAccess();
        SprayWindowResponse result = evaluate(point(25, 65, 0, 7, 10));

        assertThat(result.windows().get(0).classification()).isEqualTo(SprayClassification.UNFAVORABLE);
        assertThat(result.windows().get(0).reasons().get(0)).contains("deriva");
    }

    @Test
    void chuvaFortePrevistaGeraDesfavoravel() {
        mockAccess();
        SprayWindowResponse result = evaluate(point(25, 65, 0, 3, 80));

        assertThat(result.windows().get(0).classification()).isEqualTo(SprayClassification.UNFAVORABLE);
        assertThat(result.windows().get(0).reasons().get(0)).contains("lavagem");
    }

    @Test
    void dadosIncompletosGeramAtencao() {
        mockAccess();
        SprayWindowResponse result = evaluate(point(25, 65, 0, 0, null));

        assertThat(result.windows().get(0).classification()).isEqualTo(SprayClassification.ATTENTION);
        assertThat(result.windows().get(0).reasons().get(0)).contains("indisponivel");
    }

    @Test
    void limitesConfiguraveisSaoAplicados() {
        mockAccess();
        thresholds.setWindMaxMs(BigDecimal.valueOf(2));
        SprayWindowResponse result = evaluate(point(25, 65, 0, 3, 10));

        assertThat(result.windows().get(0).classification()).isEqualTo(SprayClassification.UNFAVORABLE);
        assertThat(result.thresholds().windMaxMs()).isEqualByComparingTo("2");
    }

    @Test
    void fonteMockEIdentificadaComoDemonstrativa() {
        mockAccess();
        SprayWindowResponse result = evaluate(point(25, 65, 0, 3, 10));

        assertThat(result.demo()).isTrue();
        assertThat(result.source()).isEqualTo("MOCK_FORECAST");
    }

    @Test
    void talhaoDeOutroUsuarioERecusado() {
        UUID userId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        when(currentUser.id()).thenReturn(userId);
        when(plotRepository.findById(plotId)).thenReturn(Optional.of(Plot.builder()
                .id(plotId).propertyId(propertyId).build()));
        when(propertyRepository.findAccessibleById(propertyId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.evaluate(plotId))
                .isInstanceOf(ResponseStatusException.class);
    }
}
