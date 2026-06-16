package br.com.ecommerce.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO para representação de Categoria na API RESTful.
 * Implementado como Java Record para garantir imutabilidade e concisão (Aula 5, Slide 24).
 */
public record CategoriaDTO(
    Long id,

    @NotBlank(message = "O nome da categoria é obrigatório.")
    @Size(min = 3, max = 100, message = "O nome da categoria deve ter entre 3 e 100 caracteres.")
    String nome
) {}
