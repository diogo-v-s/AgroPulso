package com.agropulso.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "crops")
@Getter @Setter @Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED) @AllArgsConstructor
public class Crop {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(name = "base_temp_c", nullable = false, precision = 5, scale = 2)
    private BigDecimal baseTempC;

    @Column(name = "max_stress_temp_c", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxStressTempC;

    @Column(name = "min_stress_temp_c", nullable = false, precision = 5, scale = 2)
    private BigDecimal minStressTempC;

    @Column(name = "reference_rain14d", nullable = false, precision = 8, scale = 2)
    private BigDecimal referenceRain14d;

    @Column(name = "reference_rain30d", nullable = false, precision = 8, scale = 2)
    private BigDecimal referenceRain30d;

    @Column(name = "cycle_days", nullable = false)
    private Integer cycleDays;
}
