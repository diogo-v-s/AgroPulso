package com.agropulso.domain.entity;

import com.agropulso.domain.enums.ClimateSource;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "climate_readings", uniqueConstraints = @UniqueConstraint(name = "uq_reading",
        columnNames = {"plot_id", "source", "reading_date"}))
@Getter @Setter @Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED) @AllArgsConstructor
public class ClimateReading {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "plot_id", nullable = false)
    private UUID plotId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClimateSource source;

    @Column(name = "reading_date", nullable = false)
    private LocalDate readingDate;

    @Column(name = "temp_avg", precision = 6, scale = 2)
    private BigDecimal tempAvg;

    @Column(name = "temp_max", precision = 6, scale = 2)
    private BigDecimal tempMax;

    @Column(name = "temp_min", precision = 6, scale = 2)
    private BigDecimal tempMin;

    @Column(name = "precipitation_mm", precision = 8, scale = 2)
    private BigDecimal precipitationMm;

    @Column(name = "humidity_pct", precision = 6, scale = 2)
    private BigDecimal humidityPct;

    @Column(name = "solar_radiation_mj", precision = 8, scale = 2)
    private BigDecimal solarRadiationMj;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
