package com.agropulso.web.dto;

import java.time.Instant;
import java.util.Map;

/** Erro padronizado. Mensagem sempre generica; detalhes ficam no log com referenceId. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors,
        String referenceId
) {}
