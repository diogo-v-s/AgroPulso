package com.agropulso.domain.repository;

import com.agropulso.domain.entity.Alert;
import com.agropulso.domain.enums.AlertStatus;
import com.agropulso.domain.enums.AlertType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {
    Optional<Alert> findByPlotIdAndTypeAndAlertDate(UUID plotId, AlertType type, LocalDate date);
    List<Alert> findByPlotIdOrderByAlertDateDesc(UUID plotId);
    List<Alert> findByPlotIdInAndStatusOrderByAlertDateDesc(List<UUID> plotIds, AlertStatus status);
    List<Alert> findByPlotIdInOrderByAlertDateDesc(List<UUID> plotIds);
    long countByPlotIdInAndStatus(List<UUID> plotIds, AlertStatus status);
}
