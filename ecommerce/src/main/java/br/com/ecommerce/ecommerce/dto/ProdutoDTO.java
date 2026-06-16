package br.com.ecommerce.ecommerce.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * DTO para representação de Produto na API RESTful.
 * Implementado como Java Record para garantir imutabilidade e concisão (Aula 5, Slide 24).
 */
public record ProdutoDTO(
    Long id,

    @NotBlank(message = "O nome do produto é obrigatório.")
    @Size(min = 2, max = 150, message = "O nome do produto deve ter entre 2 e 150 caracteres.")
    String nome,

    @Size(max = 500, message = "A descrição do produto não pode exceder 500 caracteres.")
    String descricao,

    @NotNull(message = "O preço do produto é obrigatório.")
    @DecimalMin(value = "0.0", inclusive = true, message = "O preço do produto não pode ser negativo.")
    BigDecimal preco,

    @NotNull(message = "A quantidade em estoque é obrigatória.")
    @Min(value = 0, message = "O estoque do produto não pode ser negativo.")
    Integer estoque,

    @NotNull(message = "O ID da categoria é obrigatório.")
    Long categoriaId,

    String categoriaNome,
    
    Long version
) {}

