package com.agropulso.service;

import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.LoginEvent;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.repository.UserRepository;
import com.google.api.client.json.webtoken.JsonWebSignature;
import com.google.api.client.json.webtoken.JsonWebToken;
import com.google.auth.oauth2.TokenVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

/** Valida o ID token emitido pelo Google e faz login/cadastro do usuario local. */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginHistoryService loginHistoryService;
    private final AuthService authService;

    @Value("${google.client-id:}")
    private String clientId;

    private static final SecureRandom RANDOM = new SecureRandom();

    public String clientId() {
        return clientId == null ? "" : clientId;
    }

    public boolean isConfigured() {
        return clientId != null && !clientId.isBlank();
    }

    @Transactional
    public com.agropulso.web.dto.auth.AuthResponse loginWithGoogle(String idToken) {
        if (!isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Login com Google nao configurado");
        }

        JsonWebToken.Payload payload = verify(idToken);
        String email = (String) payload.get("email");
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token do Google sem e-mail");
        }
        Object verified = payload.get("email_verified");
        if (!Boolean.TRUE.equals(verified) && !"true".equals(verified)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail do Google nao verificado");
        }

        String normalized = email.trim().toLowerCase();
        User user = findOrCreateUser(payload, normalized);

        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario desativado");
        }

        recordSafe(user.getId(), normalized, LoginEvent.LOGIN_SUCCESS, true);
        return authService.issueTokensFor(user);
    }

    private JsonWebToken.Payload verify(String idToken) {
        try {
            TokenVerifier verifier = TokenVerifier.newBuilder()
                    .setAudience(clientId)
                    .setIssuer("https://accounts.google.com")
                    .build();
            JsonWebSignature jws = verifier.verify(idToken);
            if (jws == null || jws.getPayload() == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token do Google invalido");
            }
            return jws.getPayload();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Falha ao validar token do Google: {}", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Nao foi possivel validar o token do Google");
        }
    }

    /**
     * Busca ou cria o usuario de forma tolerante a concorrencia (duplo clique no botao
     * do Google pode disparar duas requisicoes simultaneas). Se outra transacao criar
     * o usuario primeiro, capturamos a violacao e buscamos o registro ja existente.
     */
    private User findOrCreateUser(JsonWebToken.Payload payload, String email) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            try {
                return createFromGoogle(payload, email);
            } catch (org.springframework.dao.DataIntegrityViolationException |
                     org.springframework.orm.ObjectOptimisticLockingFailureException e) {
                log.debug("Usuario {} criado por requisicao concorrente; buscando novamente", email);
                return userRepository.findByEmail(email)
                        .orElseThrow(() -> e);
            }
        });
    }

    private User createFromGoogle(JsonWebToken.Payload payload, String email) {
        Object nameObj = payload.get("name");
        String name = nameObj != null ? nameObj.toString() : email.split("@")[0];
        // Senha aleatoria: o usuario nunca a usa (sempre entra via Google)
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String randomPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        // Sem ID manual: @GeneratedValue(UUID) gera o ID na insercao (persist, nao merge)
        return userRepository.save(User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(randomPassword))
                .role(Role.PRODUTOR)
                .enabled(true)
                .build());
    }

    private void recordSafe(UUID userId, String email, LoginEvent event, boolean success) {
        try {
            loginHistoryService.record(userId, email, event, success);
        } catch (Exception e) {
            log.warn("Falha ao registrar historico de login Google [{}]: {}", event, e.getMessage());
        }
    }
}
