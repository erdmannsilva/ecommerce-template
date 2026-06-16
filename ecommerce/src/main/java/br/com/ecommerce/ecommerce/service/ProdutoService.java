package br.com.ecommerce.ecommerce.service;

import br.com.ecommerce.ecommerce.model.Produto;
import br.com.ecommerce.ecommerce.repository.ProdutoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProdutoService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ProdutoService.class);

    public static volatile boolean simularDelayParaConcorrencia = false;

    @Autowired
    private ProdutoRepository repository;

    @Autowired
    @org.springframework.context.annotation.Lazy
    private ProdutoService self;

    public List<Produto> listarTodos() {
        return repository.findAll();
    }

    public Page<Produto> listarPaginado(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public Optional<Produto> buscarPorId(Long id) {
        return repository.findById(id);
    }

    public List<Produto> listarPorCategoria(Long categoriaId) {
        return repository.findByCategoriaId(categoriaId);
    }

    @Transactional
    public Produto salvar(Produto produto) {
        try {
            return repository.saveAndFlush(produto);
        } catch (org.springframework.orm.ObjectOptimisticLockingFailureException | jakarta.persistence.OptimisticLockException e) {
            log.warn("Conflito de concorrência detectado ao salvar o produto com ID: {}", produto.getId());
            throw new br.com.ecommerce.ecommerce.exception.ConflitoConcorrenciaException(
                "Este produto foi alterado por outro usuário. Por favor, recarregue a página e tente novamente."
            );
        }
    }

    @Transactional
    public void excluir(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Produto não encontrado com o ID: " + id);
        }
        repository.deleteById(id);
    }

    /**
     * Atualiza o preço de um produto individual em uma nova transação física isolada (Propagation.REQUIRES_NEW).
     * Se houver falha de concorrência ou validação, a transação local sofre rollback, mas a transação do lote principal continua.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void atualizarPrecoIndividual(Long produtoId, java.math.BigDecimal fator) {
        Produto produto = repository.findById(produtoId)
                .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado com ID: " + produtoId));
        
        // Simulação de delay para demonstração de concorrência / testes (Slide 43)
        if (simularDelayParaConcorrencia && "Livro B".equals(produto.getNome())) {
            try {
                log.info("Simulando delay de concorrência para o produto '{}' (ID: {})...", produto.getNome(), produtoId);
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        java.math.BigDecimal novoPreco = produto.getPreco().multiply(fator).setScale(2, java.math.RoundingMode.HALF_UP);
        if (novoPreco.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O preço final resultante (" + novoPreco + ") não pode ser menor ou igual a zero.");
        }
        
        produto.setPreco(novoPreco);
        repository.saveAndFlush(produto);
        log.info("Preço do produto '{}' (ID: {}) atualizado com sucesso para {}", produto.getNome(), produtoId, novoPreco);
    }

    /**
     * Atualização em lote dos preços dos produtos de uma categoria (Desafio Avançado).
     * Utiliza isolamento READ_COMMITTED e timeout de 30 segundos.
     */
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, timeout = 30)
    public br.com.ecommerce.ecommerce.dto.BatchUpdateResult atualizarPrecos(Long categoryId, java.math.BigDecimal fator) {
        log.info("Iniciando atualização em lote dos preços para a categoria ID: {}, fator: {}", categoryId, fator);
        
        List<Produto> produtos = repository.findByCategoriaId(categoryId);
        int total = produtos.size();
        int atualizados = 0;
        int falhas = 0;
        List<br.com.ecommerce.ecommerce.dto.BatchUpdateResult.BatchFailureDetail> detalhesFalhas = new java.util.ArrayList<>();

        for (Produto produto : produtos) {
            try {
                // Chamamos o método transacional isolado através do self proxy para que REQUIRES_NEW funcione
                self.atualizarPrecoIndividual(produto.getId(), fator);
                atualizados++;
            } catch (org.springframework.orm.ObjectOptimisticLockingFailureException | jakarta.persistence.OptimisticLockException e) {
                falhas++;
                log.warn("Erro de concorrência ao atualizar produto ID: {} no lote. Pulando para o próximo.", produto.getId());
                detalhesFalhas.add(new br.com.ecommerce.ecommerce.dto.BatchUpdateResult.BatchFailureDetail(
                    produto.getId(),
                    produto.getNome(),
                    "Conflito de concorrência: o produto foi modificado por outro usuário."
                ));
            } catch (Exception e) {
                falhas++;
                log.error("Erro ao atualizar preço do produto ID: {} no lote: {}", produto.getId(), e.getMessage());
                detalhesFalhas.add(new br.com.ecommerce.ecommerce.dto.BatchUpdateResult.BatchFailureDetail(
                    produto.getId(),
                    produto.getNome(),
                    e.getMessage()
                ));
            }
        }

        log.info("Fim da atualização em lote. Categoria: {}. Processados: {}. Sucessos: {}. Falhas: {}.", 
                categoryId, total, atualizados, falhas);
        
        return new br.com.ecommerce.ecommerce.dto.BatchUpdateResult(total, atualizados, falhas, detalhesFalhas);
    }
}

