package com.agropulso.service;

import com.agropulso.domain.entity.AuditLog;
import com.agropulso.domain.repository.AuditLogRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.web.RequestInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;
    private final CurrentUser currentUser;
    private final RequestInfo requestInfo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entity, String entityId) {
        repository.save(AuditLog.builder()
                .userId(currentUser.id())
                .action(action)
                .entity(entity)
                .entityId(entityId)
                .ipAddress(requestInfo.ip())
                .build());
    }
}
