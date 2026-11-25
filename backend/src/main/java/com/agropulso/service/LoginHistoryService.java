package com.agropulso.service;

import com.agropulso.domain.entity.LoginHistory;
import com.agropulso.domain.enums.LoginEvent;
import com.agropulso.domain.repository.LoginHistoryRepository;
import com.agropulso.web.RequestInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoginHistoryService {

    private final LoginHistoryRepository repository;
    private final RequestInfo requestInfo;

    /**
     * REQUIRES_NEW garante que o registro de falha de login persista mesmo quando
     * o metodo chamador lanca a excecao de autenticacao (que faria rollback).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID userId, String email, LoginEvent event, boolean success) {
        repository.save(LoginHistory.builder()
                .userId(userId)
                .email(email)
                .event(event)
                .success(success)
                .ipAddress(requestInfo.ip())
                .userAgent(requestInfo.userAgent())
                .build());
    }
}
