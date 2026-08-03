package br.com.ecommerce.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO para representação de Categoria na API RESTful.
 */
public record CategoriaDTO(
    @Schema(description = "ID único auto-incrementado da categoria", example = "1", readOnly = true)
    Long id,

    @Schema(description = "Nome descritivo da categoria", example = "Eletrônicos", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "O nome da categoria é obrigatório.")
    @Size(min = 3, max = 100, message = "O nome da categoria deve ter entre 3 e 100 caracteres.")
    String nome
) {}
