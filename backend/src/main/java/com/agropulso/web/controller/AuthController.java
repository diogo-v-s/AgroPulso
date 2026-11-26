package com.agropulso.web.controller;

import com.agropulso.security.CurrentUser;
import com.agropulso.service.AuthService;
import com.agropulso.service.GoogleAuthService;
import com.agropulso.web.dto.auth.AuthResponse;
import com.agropulso.web.dto.auth.GoogleLoginRequest;
import com.agropulso.web.dto.auth.LoginRequest;
import com.agropulso.web.dto.auth.RefreshRequest;
import com.agropulso.web.dto.auth.RegisterRequest;
import com.agropulso.web.dto.auth.UserDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final GoogleAuthService googleAuthService;
    private final CurrentUser currentUser;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        authService.logout();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserDto me() {
        return authService.me();
    }

    /** Client ID publico para o botao do Google no front (sem segredo). */
    @GetMapping("/google/client-id")
    public java.util.Map<String, String> googleClientId() {
        return java.util.Map.of("clientId", googleAuthService.clientId());
    }

    /** Login com Google: front envia o ID token, back valida e devolve nosso JWT. */
    @PostMapping("/google")
    public AuthResponse google(@RequestBody GoogleLoginRequest request) {
        return googleAuthService.loginWithGoogle(request.idToken());
    }
}
