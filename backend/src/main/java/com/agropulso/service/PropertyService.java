package com.agropulso.service;

import com.agropulso.domain.entity.Property;
import com.agropulso.integration.NominatimClient;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.dto.property.PropertyRequest;
import com.agropulso.web.dto.property.PropertyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PropertyService {

    private final PropertyRepository repository;
    private final NominatimClient geocoder;
    private final CurrentUser currentUser;
    private final AuditService audit;

    @Transactional
    public PropertyResponse create(PropertyRequest request) {
        Property property = Property.builder()
                .ownerId(currentUser.id())
                .name(request.name().trim())
                .address(request.address())
                .city(request.city())
                .state(request.state() == null ? null : request.state().toUpperCase())
                .build();

        String fullAddress = String.join(", ",
                request.address() == null ? "" : request.address(),
                request.city() == null ? "" : request.city(),
                request.state() == null ? "" : request.state()).replaceAll("^, |, $|, , ", "");
        final Property entity = property;
        geocoder.geocode(fullAddress).ifPresent(geo -> {
            entity.setLatitude(geo.latitude());
            entity.setLongitude(geo.longitude());
        });

        property = repository.save(entity);
        audit.record("CREATE_PROPERTY", "PROPERTY", property.getId().toString());
        return toResponse(property);
    }

    @Transactional(readOnly = true)
    public List<PropertyResponse> list() {
        return repository.findAllAccessible(currentUser.id()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PropertyResponse get(UUID id) {
        return toResponse(requireAccessible(id));
    }

    @Transactional
    public PropertyResponse update(UUID id, PropertyRequest request) {
        Property property = requireOwner(id);
        property.setName(request.name().trim());
        property.setAddress(request.address());
        property.setCity(request.city());
        property.setState(request.state() == null ? null : request.state().toUpperCase());
        repository.save(property);
        audit.record("UPDATE_PROPERTY", "PROPERTY", id.toString());
        return toResponse(property);
    }

    @Transactional
    public void delete(UUID id) {
        Property property = requireOwner(id);
        repository.delete(property);
        audit.record("DELETE_PROPERTY", "PROPERTY", id.toString());
    }

    private Property requireAccessible(UUID id) {
        return repository.findAccessibleById(id, currentUser.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriedade nao encontrada"));
    }

    private Property requireOwner(UUID id) {
        Property property = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriedade nao encontrada"));
        if (!property.getOwnerId().equals(currentUser.id())) {
            throw new AccessDeniedException("Somente o proprietario pode alterar esta propriedade");
        }
        return property;
    }

    private PropertyResponse toResponse(Property property) {
        return new PropertyResponse(property.getId(), property.getName(), property.getAddress(),
                property.getLatitude(), property.getLongitude(), property.getCity(), property.getState());
    }
}
