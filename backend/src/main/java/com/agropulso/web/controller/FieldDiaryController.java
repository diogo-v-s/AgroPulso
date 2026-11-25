package com.agropulso.web.controller;

import com.agropulso.service.FieldDiaryService;
import com.agropulso.web.dto.fielddiary.FieldActivityRequest;
import com.agropulso.web.dto.fielddiary.FieldActivityResponse;
import com.agropulso.web.dto.fielddiary.FieldDiaryResponse;
import com.agropulso.web.dto.fielddiary.RainReadingRequest;
import com.agropulso.web.dto.fielddiary.RainReadingResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/plots/{plotId}/field-diary")
@RequiredArgsConstructor
public class FieldDiaryController {

    private final FieldDiaryService service;

    @GetMapping
    public FieldDiaryResponse diary(@PathVariable UUID plotId,
                                    @RequestParam(defaultValue = "14") int days) {
        return service.diary(plotId, days);
    }

    /** Upsert por (talhao, data): reler o pluviometro no mesmo dia atualiza a leitura. */
    @PostMapping("/rain")
    public ResponseEntity<RainReadingResponse> upsertReading(@PathVariable UUID plotId,
                                                              @Valid @RequestBody RainReadingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.upsertReading(plotId, request));
    }

    @DeleteMapping("/rain/{readingId}")
    public ResponseEntity<Void> deleteReading(@PathVariable UUID plotId, @PathVariable UUID readingId) {
        service.deleteReading(plotId, readingId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/activities")
    public ResponseEntity<FieldActivityResponse> addActivity(@PathVariable UUID plotId,
                                                             @Valid @RequestBody FieldActivityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addActivity(plotId, request));
    }

    @DeleteMapping("/activities/{activityId}")
    public ResponseEntity<Void> deleteActivity(@PathVariable UUID plotId, @PathVariable UUID activityId) {
        service.deleteActivity(plotId, activityId);
        return ResponseEntity.noContent().build();
    }
}
