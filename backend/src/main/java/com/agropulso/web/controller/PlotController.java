package com.agropulso.web.controller;

import com.agropulso.service.PlotService;
import com.agropulso.service.SprayWindowService;
import com.agropulso.web.dto.indicator.IndicatorResponse;
import com.agropulso.web.dto.spray.SprayWindowResponse;
import com.agropulso.web.dto.plot.PlotRequest;
import com.agropulso.web.dto.plot.PlotResponse;
import com.agropulso.web.dto.plot.RainSeriesResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class PlotController {

    private final PlotService plotService;
    private final SprayWindowService sprayWindowService;

    @PostMapping("/api/properties/{propertyId}/plots")
    public ResponseEntity<PlotResponse> create(@PathVariable UUID propertyId,
                                               @Valid @RequestBody PlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(plotService.create(propertyId, request));
    }

    @GetMapping("/api/plots/{id}")
    public PlotResponse get(@PathVariable UUID id) {
        return plotService.get(id);
    }

    @GetMapping("/api/plots/{id}/detail")
    public com.agropulso.web.dto.plot.PlotDetailResponse detail(@PathVariable UUID id) {
        return plotService.getDetail(id);
    }

    @PutMapping("/api/plots/{id}")
    public PlotResponse update(@PathVariable UUID id, @Valid @RequestBody PlotRequest request) {
        return plotService.update(id, request);
    }

    @DeleteMapping("/api/plots/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        plotService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/plots/{id}/indicators")
    public List<IndicatorResponse> indicators(@PathVariable UUID id) {
        return plotService.indicators(id);
    }

    /** Serie diaria de chuva; days entre 1 e 90 (padrao 14). */
    @GetMapping("/api/plots/{id}/rain-series")
    public RainSeriesResponse rainSeries(@PathVariable UUID id,
                                         @RequestParam(defaultValue = "14") int days) {
        return plotService.rainSeries(id, days);
    }

    /** Janelas de aplicacao classificadas a partir da previsao. */
    @GetMapping("/api/plots/{id}/spray-windows")
    public SprayWindowResponse sprayWindows(@PathVariable UUID id) {
        return sprayWindowService.evaluate(id);
    }
}
