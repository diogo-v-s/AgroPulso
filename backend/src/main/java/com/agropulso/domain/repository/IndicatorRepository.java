package com.agropulso.domain.repository;

import com.agropulso.domain.entity.Indicator;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IndicatorRepository extends JpaRepository<Indicator, UUID> {
    Optional<Indicator> findByPlotIdAndCalculatedDate(UUID plotId, LocalDate date);
    Optional<Indicator> findTopByPlotIdOrderByCalculatedDateDesc(UUID plotId);
    List<Indicator> findByPlotIdAndCalculatedDateBetweenOrderByCalculatedDateAsc(
            UUID plotId, LocalDate from, LocalDate to);
}
