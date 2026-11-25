package com.agropulso.web.dto.alert;

/** Corpo opcional do PATCH de status: texto curto com a acao tomada. */
public record AlertStatusRequest(String resolutionNote) {}
