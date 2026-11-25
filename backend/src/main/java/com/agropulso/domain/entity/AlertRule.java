package com.agropulso.domain.entity;

import com.agropulso.domain.enums.AlertType;
import com.agropulso.domain.enums.Severity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "alert_rules")
@Getter @Setter @Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED) @AllArgsConstructor
public class AlertRule {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "plot_id", nullable = false)
    private UUID plotId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private AlertType type;

    @Column(name = "threshold_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal thresholdValue;

    @Column(name = "window_days")
    private Integer windowDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Severity severity;

    @Column(nullable = false)
    private boolean enabled;
}
