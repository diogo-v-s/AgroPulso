package com.agropulso.domain.repository;

import com.agropulso.domain.entity.Crop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CropRepository extends JpaRepository<Crop, UUID> {
    Optional<Crop> findByNameIgnoreCase(String name);
    List<Crop> findAllByOrderByNameAsc();
}
