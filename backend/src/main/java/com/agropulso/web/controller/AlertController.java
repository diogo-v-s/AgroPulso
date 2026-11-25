package com.agropulso.web.controller;

import com.agropulso.domain.enums.AlertStatus;
import com.agropulso.service.AlertService;
import com.agropulso.web.dto.alert.AlertResponse;
import com.agropulso.web.dto.alert.AlertStatusRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    /** Padrao OPEN; use ?status=ALL para o historico completo. */
    @GetMapping
    public List<AlertResponse> list(@RequestParam(required = false, defaultValue = "OPEN") String status) {
        return alertService.listForUser(status);
    }

    /** Corpo opcional com { "resolutionNote": "Irrigacao acionada" }. */
    @PatchMapping("/{id}/status")
    public AlertResponse updateStatus(@PathVariable UUID id,
                                      @RequestParam AlertStatus status,
                                      @RequestBody(required = false) AlertStatusRequest request) {
        return alertService.updateStatus(id, status, request == null ? null : request.resolutionNote());
    }
}
