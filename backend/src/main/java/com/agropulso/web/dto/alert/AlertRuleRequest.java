package com.agropulso.web.dto.alert;

import com.agropulso.domain.enums.AlertType;
import com.agropulso.domain.enums.Severity;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AlertRuleRequest(
        @NotNull AlertType type,
        @NotNull BigDecimal thresholdValue,
        Integer windowDays,
        @NotNull Severity severity,
        Boolean enabled
) {}
