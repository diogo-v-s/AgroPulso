package com.agropulso.web.dto.dashboard;

import com.agropulso.web.dto.alert.AlertResponse;
import com.agropulso.web.dto.indicator.IndicatorResponse;

import java.util.List;

public record DashboardResponse(
        long totalProperties,
        long totalPlots,
        long openAlerts,
        List<IndicatorResponse> indicators,
        List<AlertResponse> recentAlerts,
        List<PlotMapPoint> plots
) {}
