package com.agropulso.web.controller;

import com.agropulso.service.CropService;
import com.agropulso.web.dto.crop.CropResponse;
import com.agropulso.web.dto.crop.CropStageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/crops")
@RequiredArgsConstructor
public class CropController {

    private final CropService cropService;

    @GetMapping
    public List<CropResponse> list() {
        return cropService.list();
    }

    @GetMapping("/{id}")
    public CropResponse get(@PathVariable UUID id) {
        return cropService.get(id);
    }

    @GetMapping("/{id}/stages")
    public List<CropStageResponse> stages(@PathVariable UUID id) {
        return cropService.stages(id);
    }
}
