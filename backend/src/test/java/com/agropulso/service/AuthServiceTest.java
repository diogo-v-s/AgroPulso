package com.agropulso.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock AuditLogRepository auditLogRepository;
    @Mock LoginHistoryService loginHistoryService;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock CurrentUser currentUser;

    @InjectMocks AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTtlMs", 604800000L);
        user = User.builder()
                .id(UUID.randomUUID())
                .name("Diogo")
                .email("diogo@agropulso.test")
                .passwordHash("$2a$10$hash")
                .role(Role.ADMIN)
                .enabled(true)
                .build();
    }

    @Test
    void loginComCredenciaisCorretasEmiteTokensEGravaHistorico() {
        when(userRepository.findByEmail("diogo@agropulso.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senha12345", user.getPasswordHash())).thenReturn(true);
        when(jwtService.generateAccessToken(any(), anyString(), anyString())).thenReturn("jwt-token");
        when(jwtService.getAccessTokenTtlMs()).thenReturn(900000L);

        AuthResponse res = authService.login(new LoginRequest("DIOGO@AgroPulso.test ", "senha12345"));

        assertThat(res.accessToken()).isEqualTo("jwt-token");
        assertThat(res.refreshToken()).isNotBlank();
        assertThat(res.user().role()).isEqualTo("ADMIN");
        verify(loginHistoryService).record(user.getId(), "diogo@agropulso.test",
                LoginEvent.LOGIN_SUCCESS, true);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void loginNormalizaEmailComEspacosEMaiusculas() {
        when(userRepository.findByEmail("diogo@agropulso.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtService.generateAccessToken(any(), anyString(), anyString())).thenReturn("jwt");
        when(jwtService.getAccessTokenTtlMs()).thenReturn(900000L);

        authService.login(new LoginRequest("  Diogo@AGROPULSO.TEST  ", "senha12345"));

        verify(userRepository).findByEmail("diogo@agropulso.test");
    }

    @Test
    void loginComSenhaErradaLanca401EGravaFalha() {
        when(userRepository.findByEmail("diogo@agropulso.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("errada", user.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("diogo@agropulso.test", "errada")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value())
                        .isEqualTo(HttpStatus.UNAUTHORIZED.value()));

        // Usuario inexistente e senha errada devem ser tratados IGUAL (sem vazar enumeracao)
        verify(loginHistoryService).record(isNull(), eq("diogo@agropulso.test"),
                eq(LoginEvent.LOGIN_FAILURE), eq(false));
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void loginComUsuarioInexistenteTemMesmoComportamentoDeSenhaErrada() {
        when(userRepository.findByEmail("nobody@agropulso.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@agropulso.test", "qualquer")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(401));

        verify(loginHistoryService).record(isNull(), eq("nobody@agropulso.test"),
                eq(LoginEvent.LOGIN_FAILURE), eq(false));
    }

    @Test
    void falhaAoGravarHistoricoNaoMascara401DoLogin() {
        when(userRepository.findByEmail("diogo@agropulso.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("errada", user.getPasswordHash())).thenReturn(false);
        // historico falha (ex: Postgres indisponivel)
        doThrow(new RuntimeException("DB down")).when(loginHistoryService)
                .record(isNull(), eq("diogo@agropulso.test"), eq(LoginEvent.LOGIN_FAILURE), eq(false));

        // O 401 original continua sendo lançado — a falha do log não vira 500
        assertThatThrownBy(() -> authService.login(new LoginRequest("diogo@agropulso.test", "errada")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(401));
    }

    @Test
    void falhaAoGravarHistoricoNaoImpedeLoginCorreto() {
        when(userRepository.findByEmail("diogo@agropulso.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senha12345", user.getPasswordHash())).thenReturn(true);
        when(jwtService.generateAccessToken(any(), anyString(), anyString())).thenReturn("jwt");
        when(jwtService.getAccessTokenTtlMs()).thenReturn(900000L);
        doThrow(new RuntimeException("DB down")).when(loginHistoryService)
                .record(any(), anyString(), eq(LoginEvent.LOGIN_SUCCESS), eq(true));

        AuthResponse res = authService.login(new LoginRequest("diogo@agropulso.test", "senha12345"));

        assertThat(res.accessToken()).isEqualTo("jwt"); // login segue mesmo com log falhando
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshRotacionaTokenAntigoEEmiteNovoPar() {
        String raw = "refresh-token-em-claro";
        String hash = sha256(raw);
        RefreshToken token = RefreshToken.builder()
                .id(UUID.randomUUID())
                .userId(user.getId())
                .tokenHash(hash)
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(any(), anyString(), anyString())).thenReturn("novo-jwt");
        when(jwtService.getAccessTokenTtlMs()).thenReturn(900000L);

        AuthResponse res = authService.refresh(new RefreshRequest(raw));

        assertThat(res.accessToken()).isEqualTo("novo-jwt");
        assertThat(token.getRevokedAt()).isNotNull(); // token antigo revogado
        verify(loginHistoryService).record(user.getId(), user.getEmail(), LoginEvent.REFRESH, true);
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getTokenHash()).isNotEqualTo(hash); // novo hash
    }

    @Test
    void refreshComTokenRevogadoLanca401() {
        String raw = "token-revogado";
        RefreshToken token = RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(sha256(raw))
                .revokedAt(Instant.now().minusSeconds(60))
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        when(refreshTokenRepository.findByTokenHash(sha256(raw))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest(raw)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(401));

        verifyNoInteractions(loginHistoryService);
    }

    @Test
    void logoutRevogaTodosOsTokensAtivosDoUsuario() {
        UUID userId = UUID.randomUUID();
        RefreshToken t1 = RefreshToken.builder().userId(userId).tokenHash("a").expiresAt(Instant.now().plusSeconds(100)).build();
        RefreshToken t2 = RefreshToken.builder().userId(userId).tokenHash("b").expiresAt(Instant.now().plusSeconds(100)).build();
        when(currentUser.id()).thenReturn(userId);
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId)).thenReturn(List.of(t1, t2));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        authService.logout();

        assertThat(t1.getRevokedAt()).isNotNull();
        assertThat(t2.getRevokedAt()).isNotNull();
        verify(loginHistoryService).record(userId, user.getEmail(), LoginEvent.LOGOUT, true);
    }

    private String sha256(String value) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(d);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
