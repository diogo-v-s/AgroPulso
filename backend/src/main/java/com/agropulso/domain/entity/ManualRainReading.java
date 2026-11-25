package com.agropulso.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Leitura de pluviometro fisico informada pelo usuario. Nunca sobrescreve a serie automatica. */
@Entity
@Table(name = "manual_rain_readings", uniqueConstraints = @UniqueConstraint(name = "uq_manual_rain",
        columnNames = {"plot_id", "reading_date"}))
@Getter @Setter @Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED) @AllArgsConstructor
public class ManualRainReading {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "plot_id", nullable = false)
    private UUID plotId;

    @Column(name = "reading_date", nullable = false)
    private LocalDate readingDate;

    @Column(name = "rain_mm", nullable = false, precision = 8, scale = 2)
    private BigDecimal rainMm;

    @Column(length = 240)
    private String note;

    @Column(name = "recorded_by")
    private UUID recordedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
