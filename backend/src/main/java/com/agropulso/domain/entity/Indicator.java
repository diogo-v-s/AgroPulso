package com.agropulso.domain.entity;

import com.agropulso.domain.enums.IndicatorStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "indicators", uniqueConstraints = @UniqueConstraint(name = "uq_indicator",
        columnNames = {"plot_id", "calculated_date"}))
@Getter @Setter @Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED) @AllArgsConstructor
public class Indicator {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "plot_id", nullable = false)
    private UUID plotId;

    @Column(name = "calculated_date", nullable = false)
    private LocalDate calculatedDate;

    @Column(name = "gdd_accumulated", precision = 10, scale = 2)
    private BigDecimal gddAccumulated;

    @Column(name = "heat_stress_days")
    private Integer heatStressDays;

    @Column(name = "cold_stress_days")
    private Integer coldStressDays;

    @Column(name = "rain14d_mm", precision = 10, scale = 2)
    private BigDecimal rain14dMm;

    @Column(name = "rain30d_mm", precision = 10, scale = 2)
    private BigDecimal rain30dMm;

    @Column(name = "dry_days")
    private Integer dryDays;

    @Column(name = "forecast_rain7d_mm", precision = 10, scale = 2)
    private BigDecimal forecastRain7dMm;

    @Column(name = "forecast_temp_max", precision = 6, scale = 2)
    private BigDecimal forecastTempMax;

    @Column(name = "forecast_temp_min", precision = 6, scale = 2)
    private BigDecimal forecastTempMin;

    @Column(name = "forecast_dry_days")
    private Integer forecastDryDays;

    @Column(name = "forecast_humidity", precision = 6, scale = 2)
    private BigDecimal forecastHumidity;

    @Column(name = "stage_code", length = 24)
    private String stageCode;

    @Column(name = "stage_name", length = 60)
    private String stageName;

    @Column(name = "next_stage_name", length = 60)
    private String nextStageName;

    @Column(name = "gdd_to_next_stage", precision = 10, scale = 2)
    private BigDecimal gddToNextStage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private IndicatorStatus status;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;
}
