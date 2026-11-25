package com.agropulso.domain.repository;

import com.agropulso.domain.entity.ManualRainReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ManualRainReadingRepository extends JpaRepository<ManualRainReading, UUID> {
    Optional<ManualRainReading> findByPlotIdAndReadingDate(UUID plotId, LocalDate date);
    List<ManualRainReading> findByPlotIdAndReadingDateBetweenOrderByReadingDateAsc(
            UUID plotId, LocalDate from, LocalDate to);
}
