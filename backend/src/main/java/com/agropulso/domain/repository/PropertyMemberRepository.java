package com.agropulso.domain.repository;

import com.agropulso.domain.entity.PropertyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyMemberRepository extends JpaRepository<PropertyMember, UUID> {
    Optional<PropertyMember> findByPropertyIdAndUserId(UUID propertyId, UUID userId);
    List<PropertyMember> findByPropertyId(UUID propertyId);
    void deleteByPropertyId(UUID propertyId);
}
