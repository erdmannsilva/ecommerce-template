package br.com.ecommerce.ecommerce.dto;

import java.util.List;

/**
 * DTO que representa o resultado do processamento de atualização de preços em lote (Desafio Avançado).
 */
public record BatchUpdateResult(
    int processados,
    int atualizados,
    int falhas,
    List<BatchFailureDetail> detalhesFalhas
) {
    /**
     * Representa o detalhe de falha para um produto individual no lote.
     */
    public record BatchFailureDetail(
        Long produtoId,
        String produtoNome,
        String motivo
    ) {}
}
