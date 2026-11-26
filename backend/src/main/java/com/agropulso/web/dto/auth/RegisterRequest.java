package com.agropulso.web.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Nome é obrigatório") @Size(max = 120) String name,
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") @Size(max = 180) String email,
        @NotBlank(message = "Senha é obrigatória") @Size(min = 8, max = 100, message = "A senha deve ter entre 8 e 100 caracteres") String password,
        @NotBlank(message = "Confirme sua senha") String confirmPassword,
        @Size(max = 30) @Pattern(regexp = "^$|[0-9()+ \\-]{8,30}$", message = "Telefone inválido") String phone
) {}
