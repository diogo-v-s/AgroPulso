package com.agropulso.domain.repository;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.enums.ClimateSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClimateReadingRepository extends JpaRepository<ClimateReading, UUID> {
    Optional<ClimateReading> findByPlotIdAndSourceAndReadingDate(UUID plotId, ClimateSource source, LocalDate date);
    List<ClimateReading> findByPlotIdAndReadingDateBetweenOrderByReadingDateAsc(
            UUID plotId, LocalDate from, LocalDate to);
    List<ClimateReading> findByPlotIdAndSourceAndReadingDateBetweenOrderByReadingDateAsc(
            UUID plotId, ClimateSource source, LocalDate from, LocalDate to);
    List<ClimateReading> findByPlotIdAndSourceOrderByReadingDateAsc(UUID plotId, ClimateSource source);
}
