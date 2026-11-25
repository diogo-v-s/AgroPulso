package com.agropulso.web.controller;

import com.agropulso.service.DashboardService;
import com.agropulso.web.dto.dashboard.DashboardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /** propertyId ausente = todas as propriedades acessíveis; presente = filtrado e validado. */
    @GetMapping
    public DashboardResponse summary(@RequestParam(required = false) UUID propertyId) {
        return dashboardService.summary(propertyId);
    }
}
