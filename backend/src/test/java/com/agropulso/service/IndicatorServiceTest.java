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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndicatorServiceTest {

    @Mock ClimateReadingRepository readingRepository;
    @Mock CropRepository cropRepository;
    @Mock CropStageRepository stageRepository;
    @Mock IndicatorRepository indicatorRepository;
    @Mock ForecastProvider forecastProvider;

    @InjectMocks IndicatorService service;

    private Plot plot;
    private Crop crop;
    private UUID plotId;

    @BeforeEach
    void setUp() {
        plotId = UUID.randomUUID();
        plot = Plot.builder().id(plotId).name("Talhão A")
                .cropId(UUID.randomUUID())
                .plantingDate(LocalDate.now().minusDays(30))
                .latitude(BigDecimal.valueOf(-23.3))
                .longitude(BigDecimal.valueOf(-51.1))
                .build();
        crop = Crop.builder().id(plot.getCropId()).name("Soja")
                .baseTempC(BigDecimal.valueOf(10))
                .maxStressTempC(BigDecimal.valueOf(35))
                .minStressTempC(BigDecimal.valueOf(5))
                .referenceRain14d(BigDecimal.valueOf(70))
                .referenceRain30d(BigDecimal.valueOf(150))
                .cycleDays(120)
                .build();
    }

    @Test
    void calculaGddPelaMediaDeTmaxETmin() {
        LocalDate today = LocalDate.now();
        // tempAvg diferente da media de Tmax/Tmin para garantir qual formula foi usada
        ClimateReading r1 = reading(today.minusDays(2), 22, 30, 20, 5);
        ClimateReading r2 = reading(today.minusDays(1), 10, 12, 4, 0); // media 8 -> abaixo da base
        ClimateReading r3 = reading(today, 25, 32, 24, 3);

        when(cropRepository.findById(plot.getCropId())).thenReturn(Optional.of(crop));
        when(readingRepository.findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER))
                .thenReturn(List.of(r1, r2, r3));
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of());
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        // ((30+20)/2 - 10) + 0 + ((32+24)/2 - 10) = 15 + 0 + 18 = 33
        assertThat(result.getGddAccumulated()).isEqualByComparingTo("33");
        assertThat(result.getHeatStressDays()).isZero(); // nenhum Tmax > 35
    }

    @Test
    void usaTempAvgComoFallbackQuandoFaltaTmaxOuTmin() {
        LocalDate today = LocalDate.now();
        ClimateReading parcial = ClimateReading.builder().plotId(plotId).source(ClimateSource.NASA_POWER)
                .readingDate(today).tempAvg(BigDecimal.valueOf(25))
                .precipitationMm(BigDecimal.ZERO).createdAt(Instant.now()).build();

        when(cropRepository.findById(plot.getCropId())).thenReturn(Optional.of(crop));
        when(readingRepository.findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER))
                .thenReturn(List.of(parcial));
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of());
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        assertThat(result.getGddAccumulated()).isEqualByComparingTo("15");
    }

    @Test
    void statusFicaCriticoQuandoPrevisaoDeCalorExcedeLimiteDaCultura() {
        mockHistoricoNormal();
        // Previsao com Tmax 38 > limite 35 => CRITICAL mesmo sem estresse historico
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of(
                point(LocalDate.now(), 38.0, 40.0, 0.0)));
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        assertThat(result.getStatus()).isEqualTo(IndicatorStatus.CRITICAL);
        assertThat(result.getForecastTempMax()).isEqualByComparingTo("38");
    }

    @Test
    void statusFicaAtencaoComSecaPrevistaModerada() {
        mockHistoricoNormal();
        // 4 dias secos previstos => ATENCAO (limite CRITICAL e 5)
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of(
                point(LocalDate.now(), 28.0, 40.0, 0.0),
                point(LocalDate.now().plusDays(1), 27.0, 40.0, 0.0),
                point(LocalDate.now().plusDays(2), 27.0, 40.0, 0.0),
                point(LocalDate.now().plusDays(3), 26.0, 40.0, 0.0)));
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        assertThat(result.getStatus()).isEqualTo(IndicatorStatus.ATTENTION);
    }

    @Test
    void historicoNormalESemRiscoPrevistoResultaEmOk() {
        mockHistoricoNormal();
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of(
                point(LocalDate.now(), 28.0, 60.0, 10.0)));
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        assertThat(result.getStatus()).isEqualTo(IndicatorStatus.OK);
    }

    @Test
    void semHistoricoNaoCalculaIndicador() {
        when(cropRepository.findById(plot.getCropId())).thenReturn(Optional.of(crop));
        when(readingRepository.findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER))
                .thenReturn(List.of());

        assertThat(service.recalculate(plotId, plot)).isNull();
    }

    @Test
    void determinaEstagioEProximoPeloGddAcumulado() {
        LocalDate today = LocalDate.now();
        List<ClimateReading> history = new java.util.ArrayList<>();
        for (int i = 7; i >= 0; i--) {
            history.add(reading(today.minusDays(i), 90, 100, 80, 0)); // 80 GDD/dia => 640
        }
        when(cropRepository.findById(plot.getCropId())).thenReturn(Optional.of(crop));
        when(stageRepository.findByCropIdOrderBySortOrderAsc(crop.getId())).thenReturn(List.of(
                stage("GERMINACAO", "Germinação", "0", 1),
                stage("VEGETATIVO", "Desenvolvimento vegetativo", "100", 2),
                stage("FLORACAO", "Floração", "550", 3),
                stage("ENCHIMENTO", "Enchimento de grãos", "750", 4),
                stage("MATURACAO", "Maturação", "1000", 5)));
        when(readingRepository.findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER))
                .thenReturn(history);
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of());
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        assertThat(result.getGddAccumulated()).isEqualByComparingTo("640");
        assertThat(result.getStageCode()).isEqualTo("FLORACAO");
        assertThat(result.getStageName()).isEqualTo("Floração");
        assertThat(result.getNextStageName()).isEqualTo("Enchimento de grãos");
        assertThat(result.getGddToNextStage()).isEqualByComparingTo("110");
    }

    @Test
    void calorNaFloracaoElevaStatusParaCritico() {
        LocalDate today = LocalDate.now();
        when(cropRepository.findById(plot.getCropId())).thenReturn(Optional.of(crop));
        when(stageRepository.findByCropIdOrderBySortOrderAsc(crop.getId())).thenReturn(List.of(
                stage("GERMINACAO", "Germinação", "0", 1),
                stage("FLORACAO", "Floração", "10", 2),
                stage("MATURACAO", "Maturação", "100", 3)));
        when(readingRepository.findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER))
                .thenReturn(List.of(reading(today, 30, 34, 26, 5))); // GDD 20 => floracao
        // 33 C = maxStress(35) - 2: sem estagio seria ATENCAO; na floracao e CRITICO
        when(forecastProvider.forecast(any(), any())).thenReturn(List.of(point(today, 33.0, 50.0, 0.0)));
        when(indicatorRepository.findByPlotIdAndCalculatedDate(eq(plotId), any())).thenReturn(Optional.empty());
        when(indicatorRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Indicator result = service.recalculate(plotId, plot);

        assertThat(result.getStageCode()).isEqualTo("FLORACAO");
        assertThat(result.getStatus()).isEqualTo(IndicatorStatus.CRITICAL);
    }

    private CropStage stage(String code, String name, String gddStart, int order) {
        return CropStage.builder().id(UUID.randomUUID()).cropId(crop.getId()).code(code).name(name)
                .gddStart(new BigDecimal(gddStart)).sortOrder(order).build();
    }

    private void mockHistoricoNormal() {
        when(cropRepository.findById(plot.getCropId())).thenReturn(Optional.of(crop));
        when(readingRepository.findByPlotIdAndSourceOrderByReadingDateAsc(plotId, ClimateSource.NASA_POWER))
                .thenReturn(List.of(reading(LocalDate.now(), 25, 30, 20, 80)));
    }

    private ClimateReading reading(LocalDate date, double avg, double max, double min, double rain) {
        return ClimateReading.builder().plotId(plotId).source(ClimateSource.NASA_POWER)
                .readingDate(date).tempAvg(BigDecimal.valueOf(avg)).tempMax(BigDecimal.valueOf(max))
                .tempMin(BigDecimal.valueOf(min)).precipitationMm(BigDecimal.valueOf(rain))
                .createdAt(Instant.now()).build();
    }

    private ForecastPoint point(LocalDate date, double temp, double humidity, double rain) {
        return new ForecastPoint(date.atTime(12, 0), BigDecimal.valueOf(temp),
                BigDecimal.valueOf(humidity), BigDecimal.valueOf(rain));
    }
}
