package com.agropulso.domain.repository;

import com.agropulso.domain.entity.Plot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlotRepository extends JpaRepository<Plot, UUID> {
    List<Plot> findByPropertyId(UUID propertyId);
    List<Plot> findByPropertyIdIn(List<UUID> propertyIds);
    Optional<Plot> findByIdAndPropertyId(UUID id, UUID propertyId);
}
