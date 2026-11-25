package com.agropulso.domain.repository;

import com.agropulso.domain.entity.FieldActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FieldActivityRepository extends JpaRepository<FieldActivity, UUID> {
    List<FieldActivity> findByPlotIdOrderByActivityDateDesc(UUID plotId);
}
