package com.agropulso.domain.repository;

import com.agropulso.domain.entity.CropStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CropStageRepository extends JpaRepository<CropStage, UUID> {
    List<CropStage> findByCropIdOrderBySortOrderAsc(UUID cropId);
}
