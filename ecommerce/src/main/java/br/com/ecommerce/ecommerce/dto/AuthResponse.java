package br.com.ecommerce.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO (Data Transfer Object) para retornar o Token JWT gerado após a autenticação bem-sucedida.
 */
public record AuthResponse(
    @Schema(description = "Token JWT gerado pelo sistema. Deve ser enviado no cabeçalho Authorization prefixado com 'Bearer '.", example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkBlbWFpbC5jb20iLCJpYXQiOjE2NzEwMzQwMDAsImV4cCI6MTY3MTAzNzYwMH0.signature")
    String token
) {}
