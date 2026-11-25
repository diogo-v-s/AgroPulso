package com.agropulso.integration.model;

import java.math.BigDecimal;

public record GeoResult(BigDecimal latitude, BigDecimal longitude, String displayName) {}
