package com.agropulso.service;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.FieldActivity;
import com.agropulso.domain.entity.ManualRainReading;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.enums.FieldActivityType;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.FieldActivityRepository;
import com.agropulso.domain.repository.ManualRainReadingRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.fielddiary.FieldActivityRequest;
import com.agropulso.web.dto.fielddiary.FieldDiaryResponse;
import com.agropulso.web.dto.fielddiary.RainReadingRequest;
import com.agropulso.web.dto.fielddiary.RainReadingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FieldDiaryServiceTest {

    @Mock ManualRainReadingRepository readingRepository;
    @Mock FieldActivityRepository activityRepository;
    @Mock ClimateReadingRepository climateReadingRepository;
    @Mock PlotRepository plotRepository;
    @Mock PropertyRepository propertyRepository;
    @Mock CurrentUser currentUser;
    @Mock AuditService audit;

    private FieldDiaryService service;
    private final UUID plotId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new FieldDiaryService(readingRepository, activityRepository, climateReadingRepository,
                plotRepository, propertyRepository, currentUser, audit);
    }

    private void mockAccess() {
        UUID propertyId = UUID.randomUUID();
        when(currentUser.id()).thenReturn(userId);
        when(plotRepository.findById(plotId)).thenReturn(Optional.of(Plot.builder()
                .id(plotId).propertyId(propertyId).name("Talhao A").build()));
        when(propertyRepository.findAccessibleById(propertyId, userId))
                .thenReturn(Optional.of(Property.builder().id(propertyId).build()));
    }

    @Test
    void criaLeituraManualComUsuarioEData() {
        mockAccess();
        when(readingRepository.findByPlotIdAndReadingDate(plotId, LocalDate.now())).thenReturn(Optional.empty());
        when(readingRepository.save(any())).thenAnswer(i -> {
            ManualRainReading saved = i.getArgument(0);
            if (saved.getId() == null) saved.setId(UUID.randomUUID()); // gerado pelo JPA no runtime
            return saved;
        });

        RainReadingResponse result = service.upsertReading(plotId,
                new RainReadingRequest(LocalDate.now(), BigDecimal.valueOf(12.5), "  pluviometro  "));

        ArgumentCaptor<ManualRainReading> captor = ArgumentCaptor.forClass(ManualRainReading.class);
        verify(readingRepository).save(captor.capture());
        assertThat(captor.getValue().getRecordedBy()).isEqualTo(userId);
        assertThat(captor.getValue().getNote()).isEqualTo("pluviometro");
        assertThat(result.rainMm()).isEqualByComparingTo("12.5");
        verify(audit).record(eq("CREATE_MANUAL_RAIN"), eq("MANUAL_RAIN"), any());
    }

    @Test
    void relerMesmaDataAtualizaEAuditaComoUpdate() {
        mockAccess();
        ManualRainReading existing = ManualRainReading.builder().id(UUID.randomUUID()).plotId(plotId)
                .readingDate(LocalDate.now()).rainMm(BigDecimal.TEN).build();
        when(readingRepository.findByPlotIdAndReadingDate(plotId, LocalDate.now()))
                .thenReturn(Optional.of(existing));
        when(readingRepository.save(any())).thenAnswer(i -> {
            ManualRainReading saved = i.getArgument(0);
            if (saved.getId() == null) saved.setId(UUID.randomUUID()); // gerado pelo JPA no runtime
            return saved;
        });

        RainReadingResponse result = service.upsertReading(plotId,
                new RainReadingRequest(LocalDate.now(), BigDecimal.valueOf(14), null));

        assertThat(result.rainMm()).isEqualByComparingTo("14");
        verify(audit).record(eq("UPDATE_MANUAL_RAIN"), eq("MANUAL_RAIN"), any());
    }

    @Test
    void registraAtividadeDeManejo() {
        mockAccess();
        when(activityRepository.save(any())).thenAnswer(i -> {
            FieldActivity saved = i.getArgument(0);
            saved.setId(UUID.randomUUID()); // gerado pelo JPA no runtime
            return saved;
        });

        var result = service.addActivity(plotId, new FieldActivityRequest(LocalDate.now(),
                FieldActivityType.ADUBACAO, "Urea", "Aplicada antes da chuva"));

        ArgumentCaptor<FieldActivity> captor = ArgumentCaptor.forClass(FieldActivity.class);
        verify(activityRepository).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(FieldActivityType.ADUBACAO);
        assertThat(captor.getValue().getRecordedBy()).isEqualTo(userId);
        assertThat(result.type()).isEqualTo("ADUBACAO");
    }

    @Test
    void diarioComparaManualComAutomaticoSemModificarSerieAutomatica() {
        mockAccess();
        LocalDate today = LocalDate.now();
        ManualRainReading manual = ManualRainReading.builder().id(UUID.randomUUID()).plotId(plotId)
                .readingDate(today).rainMm(BigDecimal.valueOf(14)).build();
        ClimateReading automatic = ClimateReading.builder().plotId(plotId)
                .source(ClimateSource.NASA_POWER).readingDate(today)
                .precipitationMm(BigDecimal.TEN).build();
        when(readingRepository.findByPlotIdAndReadingDateBetweenOrderByReadingDateAsc(
                eq(plotId), any(), any())).thenReturn(List.of(manual));
        when(climateReadingRepository
                .findByPlotIdAndSourceAndReadingDateBetweenOrderByReadingDateAsc(
                        eq(plotId), eq(ClimateSource.NASA_POWER), any(), any()))
                .thenReturn(List.of(automatic));
        when(activityRepository.findByPlotIdOrderByActivityDateDesc(plotId)).thenReturn(List.of());

        FieldDiaryResponse result = service.diary(plotId, 14);

        assertThat(result.comparison()).hasSize(1);
        assertThat(result.comparison().get(0).automaticMm()).isEqualByComparingTo("10");
        assertThat(result.comparison().get(0).deltaMm()).isEqualByComparingTo("4");
        assertThat(result.manualTotalMm()).isEqualByComparingTo("14");
        assertThat(result.automaticTotalMm()).isEqualByComparingTo("10");
        assertThat(result.ratio()).isEqualByComparingTo("1.40");
        verify(climateReadingRepository, never()).save(any());
    }

    @Test
    void diarioDeOutroUsuarioERecusado() {
        UUID propertyId = UUID.randomUUID();
        when(currentUser.id()).thenReturn(userId);
        when(plotRepository.findById(plotId)).thenReturn(Optional.of(Plot.builder()
                .id(plotId).propertyId(propertyId).build()));
        when(propertyRepository.findAccessibleById(propertyId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.diary(plotId, 14))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void exclusaoDeLeituraDeOutroTalhaoERecusada() {
        mockAccess();
        ManualRainReading reading = ManualRainReading.builder().id(UUID.randomUUID())
                .plotId(UUID.randomUUID()).readingDate(LocalDate.now())
                .rainMm(BigDecimal.ONE).createdAt(Instant.now()).build();
        when(readingRepository.findById(reading.getId())).thenReturn(Optional.of(reading));

        assertThatThrownBy(() -> service.deleteReading(plotId, reading.getId()))
                .isInstanceOf(ResponseStatusException.class);
        verify(readingRepository, never()).delete(any());
    }
}
