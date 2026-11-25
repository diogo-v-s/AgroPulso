package com.agropulso.domain.repository;

import com.agropulso.domain.entity.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyRepository extends JpaRepository<Property, UUID> {

    List<Property> findByOwnerId(UUID ownerId);

    @Query("""
        select p from Property p
        where p.id = :id
          and (p.ownerId = :userId or exists (
              select 1 from PropertyMember m
              where m.propertyId = p.id and m.userId = :userId))
        """)
    Optional<Property> findAccessibleById(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("""
        select p from Property p
        where p.ownerId = :userId or exists (
            select 1 from PropertyMember m
            where m.propertyId = p.id and m.userId = :userId)
        """)
    List<Property> findAllAccessible(@Param("userId") UUID userId);
}
