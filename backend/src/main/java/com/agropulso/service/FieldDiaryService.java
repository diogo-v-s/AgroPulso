package com.agropulso.service;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.FieldActivity;
import com.agropulso.domain.entity.ManualRainReading;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.FieldActivityRepository;
import com.agropulso.domain.repository.ManualRainReadingRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.fielddiary.FieldActivityRequest;
import com.agropulso.web.dto.fielddiary.FieldActivityResponse;
import com.agropulso.web.dto.fielddiary.FieldDiaryResponse;
import com.agropulso.web.dto.fielddiary.RainComparison;
import com.agropulso.web.dto.fielddiary.RainReadingRequest;
import com.agropulso.web.dto.fielddiary.RainReadingResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Diario de campo: leitura manual e eventos de manejo com isolamento por propriedade. */
@Service
@RequiredArgsConstructor
public class FieldDiaryService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ManualRainReadingRepository readingRepository;
    private final FieldActivityRepository activityRepository;
    private final ClimateReadingRepository climateReadingRepository;
    private final PlotRepository plotRepository;
    private final PropertyRepository propertyRepository;
    private final CurrentUser currentUser;
    private final AuditService audit;

    @Transactional
    public RainReadingResponse upsertReading(UUID plotId, RainReadingRequest request) {
        requirePlot(plotId);
        ManualRainReading reading = readingRepository.findByPlotIdAndReadingDate(plotId, request.date())
                .orElseGet(() -> ManualRainReading.builder()
                        .plotId(plotId).readingDate(request.date()).build());
        boolean existed = reading.getId() != null;
        reading.setRainMm(request.rainMm());
        reading.setNote(trim(request.note(), 240));
        reading.setRecordedBy(currentUser.id());
        ManualRainReading saved = readingRepository.save(reading);
        audit.record(existed ? "UPDATE_MANUAL_RAIN" : "CREATE_MANUAL_RAIN",
                "MANUAL_RAIN", saved.getId().toString());
        return toResponse(saved);
    }

    @Transactional
    public void deleteReading(UUID plotId, UUID readingId) {
        requirePlot(plotId);
        ManualRainReading reading = readingRepository.findById(readingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leitura nao encontrada"));
        if (!reading.getPlotId().equals(plotId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Leitura nao encontrada");
        }
        readingRepository.delete(reading);
        audit.record("DELETE_MANUAL_RAIN", "MANUAL_RAIN", readingId.toString());
    }

    @Transactional
    public FieldActivityResponse addActivity(UUID plotId, FieldActivityRequest request) {
        requirePlot(plotId);
        FieldActivity activity = FieldActivity.builder().plotId(plotId)
                .activityDate(request.date())
                .type(request.type())
                .product(trim(request.product(), 120))
                .note(trim(request.note(), 500))
                .recordedBy(currentUser.id())
                .build();
        FieldActivity saved = activityRepository.save(activity);
        audit.record("CREATE_FIELD_ACTIVITY", "FIELD_ACTIVITY", saved.getId().toString());
        return toResponse(saved);
    }

    @Transactional
    public void deleteActivity(UUID plotId, UUID activityId) {
        requirePlot(plotId);
        FieldActivity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atividade nao encontrada"));
        if (!activity.getPlotId().equals(plotId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Atividade nao encontrada");
        }
        activityRepository.delete(activity);
        audit.record("DELETE_FIELD_ACTIVITY", "FIELD_ACTIVITY", activityId.toString());
    }

    @Transactional(readOnly = true)
    public FieldDiaryResponse diary(UUID plotId, int days) {
        Plot plot = requirePlot(plotId);
        int window = Math.min(Math.max(days, 1), 90);
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(window - 1L);

        List<ManualRainReading> readings = readingRepository
                .findByPlotIdAndReadingDateBetweenOrderByReadingDateAsc(plotId, from, today);
        Map<LocalDate, BigDecimal> automaticByDate = climateReadingRepository
                .findByPlotIdAndSourceAndReadingDateBetweenOrderByReadingDateAsc(
                        plotId, ClimateSource.NASA_POWER, from, today)
                .stream()
                .collect(Collectors.toMap(ClimateReading::getReadingDate,
                        r -> nz(r.getPrecipitationMm()), (a, b) -> a));

        // Comparacao informativa: a leitura manual nunca substitui a serie automatica
        List<RainComparison> comparison = readings.stream().map(reading -> {
            BigDecimal automatic = automaticByDate.get(reading.getReadingDate());
            BigDecimal delta = automatic == null ? null : reading.getRainMm().subtract(automatic);
            return new RainComparison(reading.getReadingDate(), reading.getRainMm(), automatic, delta);
        }).toList();

        BigDecimal manualTotal = readings.stream()
                .map(r -> nz(r.getRainMm())).reduce(ZERO, BigDecimal::add);
        BigDecimal automaticTotal = automaticByDate.values().stream()
                .reduce(ZERO, BigDecimal::add);
        BigDecimal ratio = automaticTotal.compareTo(ZERO) > 0
                ? manualTotal.divide(automaticTotal, 2, RoundingMode.HALF_UP) : null;

        List<FieldActivityResponse> activities = activityRepository
                .findByPlotIdOrderByActivityDateDesc(plotId)
                .stream().limit(50).map(this::toResponse).toList();

        return new FieldDiaryResponse(plotId, plot.getName(), window,
                readings.stream().map(this::toResponse).toList(), comparison,
                manualTotal, automaticTotal, ratio, activities);
    }

    private Plot requirePlot(UUID plotId) {
        Plot plot = plotRepository.findById(plotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talhao nao encontrado"));
        propertyRepository.findAccessibleById(plot.getPropertyId(), currentUser.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriedade nao encontrada"));
        return plot;
    }

    private RainReadingResponse toResponse(ManualRainReading r) {
        return new RainReadingResponse(r.getId(), r.getPlotId(), r.getReadingDate(), r.getRainMm(),
                r.getNote(), r.getRecordedBy(), r.getCreatedAt());
    }

    private FieldActivityResponse toResponse(FieldActivity a) {
        return new FieldActivityResponse(a.getId(), a.getPlotId(), a.getActivityDate(),
                a.getType().name(), a.getProduct(), a.getNote(), a.getRecordedBy(), a.getCreatedAt());
    }

    private String trim(String value, int max) {
        if (value == null) return null;
        String result = value.trim();
        return result.isEmpty() || result.length() > max ? (result.length() > max ? result.substring(0, max) : null) : result;
    }

    private BigDecimal nz(BigDecimal value) { return value == null ? ZERO : value; }
}
