package com.agropulso.domain.repository;

import com.agropulso.domain.entity.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlertRuleRepository extends JpaRepository<AlertRule, UUID> {
    List<AlertRule> findByPlotIdAndEnabledTrue(UUID plotId);
    List<AlertRule> findByPlotId(UUID plotId);
}
