package com.agropulso.web.controller;

import com.agropulso.service.PlotService;
import com.agropulso.service.PropertyService;
import com.agropulso.web.dto.plot.PlotResponse;
import com.agropulso.web.dto.property.PropertyRequest;
import com.agropulso.web.dto.property.PropertyResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;
    private final PlotService plotService;

    @GetMapping
    public List<PropertyResponse> list() {
        return propertyService.list();
    }

    @PostMapping
    public ResponseEntity<PropertyResponse> create(@Valid @RequestBody PropertyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(propertyService.create(request));
    }

    @GetMapping("/{id}")
    public PropertyResponse get(@PathVariable UUID id) {
        return propertyService.get(id);
    }

    @PutMapping("/{id}")
    public PropertyResponse update(@PathVariable UUID id, @Valid @RequestBody PropertyRequest request) {
        return propertyService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        propertyService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/plots")
    public List<PlotResponse> listPlots(@PathVariable UUID id) {
        return plotService.listByProperty(id);
    }
}
