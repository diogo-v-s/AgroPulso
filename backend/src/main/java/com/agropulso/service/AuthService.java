package com.agropulso.service;

import com.agropulso.domain.entity.AuditLog;
import com.agropulso.domain.entity.RefreshToken;
import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.LoginEvent;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.repository.AuditLogRepository;
import com.agropulso.domain.repository.RefreshTokenRepository;
import com.agropulso.domain.repository.UserRepository;
import com.agropulso.security.CurrentUser;
import com.agropulso.security.JwtService;
import com.agropulso.web.dto.auth.AuthResponse;
import com.agropulso.web.dto.auth.LoginRequest;
import com.agropulso.web.dto.auth.RefreshRequest;
import com.agropulso.web.dto.auth.RegisterRequest;
import com.agropulso.web.dto.auth.UserDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final LoginHistoryService loginHistoryService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    @Value("${jwt.refresh-token-ttl-ms}")
    private long refreshTtlMs;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ja cadastrado");
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "As senhas nao coincidem");
        }
        User user = userRepository.save(User.builder()
                .name(request.name().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.PRODUTOR)
                .enabled(true)
                .phone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim())
                .build());

        auditSafe(user.getId(), "REGISTER", "USER", user.getId().toString());
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordSafe(null, email, LoginEvent.LOGIN_FAILURE, false);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou senha invalidos");
        }
        if (!user.isEnabled()) {
            recordSafe(user.getId(), email, LoginEvent.LOGIN_FAILURE, false);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario desativado");
        }

        recordSafe(user.getId(), email, LoginEvent.LOGIN_SUCCESS, true);
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash(request.refreshToken()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token invalido"));

        if (token.getRevokedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expirado ou revogado");
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario nao encontrado"));

        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario desativado");
        }

        token.setRevokedAt(Instant.now());
        recordSafe(user.getId(), user.getEmail(), LoginEvent.REFRESH, true);
        return issueTokens(user);
    }

    @Transactional
    public void logout() {
        UUID userId = currentUser.id();
        refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId)
                .forEach(token -> token.setRevokedAt(Instant.now()));

        String email = userRepository.findById(userId).map(User::getEmail).orElse(null);
        recordSafe(userId, email, LoginEvent.LOGOUT, true);
        auditSafe(userId, "LOGOUT", "USER", userId.toString());
    }

    @Transactional(readOnly = true)
    public UserDto me() {
        return userRepository.findById(currentUser.id())
                .map(UserDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario nao encontrado"));
    }

    /** Emite o par de tokens para um usuario ja autenticado (usado tambem pelo login com Google). */
    public AuthResponse issueTokensFor(User user) {
        return issueTokens(user);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        refreshTokenRepository.save(RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(hash(rawRefresh))
                .expiresAt(Instant.now().plusMillis(refreshTtlMs))
                .build());

        return new AuthResponse(accessToken, rawRefresh, "Bearer",
                jwtService.getAccessTokenTtlMs() / 1000, UserDto.from(user));
    }

    /**
     * Registro de historico e best-effort: uma falha de auditoria nunca deve
     * impedir a autenticacao (nem mascarar o 401/403 original).
     */
    private void recordSafe(UUID userId, String email, LoginEvent event, boolean success) {
        try {
            loginHistoryService.record(userId, email, event, success);
        } catch (Exception e) {
            log.warn("Falha ao registrar historico de login [{}]: {}", event, e.getMessage());
        }
    }

    private void auditSafe(UUID userId, String action, String entity, String entityId) {
        try {
            auditLogRepository.save(AuditLog.builder()
                    .userId(userId)
                    .action(action)
                    .entity(entity)
                    .entityId(entityId)
                    .build());
        } catch (Exception e) {
            log.warn("Falha ao registrar auditoria [{}]: {}", action, e.getMessage());
        }
    }

    private String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar hash do token", e);
        }
    }
}
