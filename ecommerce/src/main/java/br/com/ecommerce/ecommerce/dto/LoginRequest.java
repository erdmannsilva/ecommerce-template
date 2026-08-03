package br.com.ecommerce.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO (Data Transfer Object) para capturar a requisição de Login e Registro.
 */
public record LoginRequest(
    @Schema(description = "E-mail do usuário para autenticação", example = "admin@email.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Por favor, forneça um endereço de e-mail válido.")
    String email,

    @Schema(description = "Senha do usuário para autenticação (mínimo de 6 caracteres)", example = "admin123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "A senha é obrigatória.")
    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres.")
    String senha
) {}
