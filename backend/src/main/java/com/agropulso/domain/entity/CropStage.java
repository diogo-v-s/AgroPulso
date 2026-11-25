package com.agropulso.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "crop_stages", uniqueConstraints = @UniqueConstraint(name = "uq_crop_stage",
        columnNames = {"crop_id", "code"}))
@Getter @Setter @Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED) @AllArgsConstructor
public class CropStage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "crop_id", nullable = false)
    private UUID cropId;

    @Column(nullable = false, length = 24)
    private String code;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(name = "gdd_start", nullable = false, precision = 10, scale = 2)
    private BigDecimal gddStart;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
