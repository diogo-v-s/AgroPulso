package com.agropulso.web.controller;

import com.agropulso.service.ClimateIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ingestion")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class IngestionController {

    private final ClimateIngestionService ingestionService;

    @PostMapping("/history")
    public Map<String, String> ingestHistory() {
        ingestionService.ingestHistoryForAll();
        return Map.of("status", "Ingestao historica concluida");
    }

    @PostMapping("/forecast")
    public Map<String, String> ingestForecast() {
        ingestionService.ingestForecastForAll();
        return Map.of("status", "Ingestao de previsao concluida");
    }
}
