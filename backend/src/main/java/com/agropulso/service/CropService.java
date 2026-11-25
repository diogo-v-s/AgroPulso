package com.agropulso.service;

import com.agropulso.domain.entity.Crop;
import com.agropulso.domain.repository.CropRepository;
import com.agropulso.domain.repository.CropStageRepository;
import com.agropulso.web.dto.crop.CropResponse;
import com.agropulso.web.dto.crop.CropStageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CropService {

    private final CropRepository repository;
    private final CropStageRepository stageRepository;

    public List<CropResponse> list() {
        return repository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    public CropResponse get(UUID id) {
        return repository.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cultura nao encontrada"));
    }

    /** Tabela de GDD de referencia por estagio fenologico. */
    public List<CropStageResponse> stages(UUID id) {
        findEntity(id);
        return stageRepository.findByCropIdOrderBySortOrderAsc(id).stream()
                .map(s -> new CropStageResponse(s.getCode(), s.getName(), s.getGddStart(), s.getSortOrder()))
                .toList();
    }

    public Crop findEntity(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cultura invalida"));
    }

    private CropResponse toResponse(Crop crop) {
        return new CropResponse(crop.getId(), crop.getName(), crop.getBaseTempC(),
                crop.getMaxStressTempC(), crop.getMinStressTempC(), crop.getReferenceRain14d(),
                crop.getReferenceRain30d(), crop.getCycleDays());
    }
}
