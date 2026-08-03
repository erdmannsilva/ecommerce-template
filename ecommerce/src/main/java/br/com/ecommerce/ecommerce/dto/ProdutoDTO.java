package br.com.ecommerce.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * DTO para representação de Produto na API RESTful.
 */
public record ProdutoDTO(
    @Schema(description = "ID único auto-incrementado do produto", example = "1", readOnly = true)
    Long id,

    @Schema(description = "Nome do produto", example = "Notebook Gamer Dell G15", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "O nome do produto é obrigatório.")
    @Size(min = 2, max = 150, message = "O nome do produto deve ter entre 2 e 150 caracteres.")
    String nome,

    @Schema(description = "Descrição detalhada do produto", example = "Intel Core i7, 16GB RAM, SSD 512GB, RTX 3060, Tela 15.6 FHD")
    @Size(max = 500, message = "A descrição do produto não pode exceder 500 caracteres.")
    String descricao,

    @Schema(description = "Preço unitário do produto em reais", example = "5899.90", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "O preço do produto é obrigatório.")
    @DecimalMin(value = "0.0", inclusive = true, message = "O preço do produto não pode ser negativo.")
    BigDecimal preco,

    @Schema(description = "Quantidade de itens disponíveis no estoque", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "A quantidade em estoque é obrigatória.")
    @Min(value = 0, message = "O estoque do produto não pode ser negativo.")
    Integer estoque,

    @Schema(description = "ID da categoria à qual o produto pertence", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "O ID da categoria é obrigatório.")
    Long categoriaId,

    @Schema(description = "Nome da categoria associada ao produto", example = "Informática", readOnly = true)
    String categoriaNome,
    
    @Schema(description = "Versão do registro da tabela para controle de concorrência otimista (JPA Lock Version)", example = "0")
    Long version
) {}
