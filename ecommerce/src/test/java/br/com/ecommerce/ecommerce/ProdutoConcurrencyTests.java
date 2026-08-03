package br.com.ecommerce.ecommerce;

import br.com.ecommerce.ecommerce.exception.ConflitoConcorrenciaException;
import br.com.ecommerce.ecommerce.model.Categoria;
import br.com.ecommerce.ecommerce.model.Produto;
import br.com.ecommerce.ecommerce.repository.CategoriaRepository;
import br.com.ecommerce.ecommerce.repository.ProdutoRepository;
import br.com.ecommerce.ecommerce.service.ProdutoService;
import br.com.ecommerce.ecommerce.dto.BatchUpdateResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
public class ProdutoConcurrencyTests {

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void testConflitoConcorrenciaOtimista_DeveLancarExcecaoERollback() {
        // Arrange
        Categoria cat = new Categoria();
        cat.setNome("Eletrônicos Concorrência");
        cat = categoriaRepository.save(cat);

        Produto prod = new Produto();
        prod.setNome("Notebook Gamer Pro");
        prod.setPreco(new BigDecimal("5000.00"));
        prod.setEstoque(5);
        prod.setCategoria(cat);
        prod = produtoService.salvar(prod); // Salvo inicialmente, version deve ser 0

        Long prodId = prod.getId();
        Long originalVersion = prod.getVersion();
        assertNotNull(originalVersion);

        // Simula o Administrador A carregando o produto em sua tela
        Produto adminA = produtoService.buscarPorId(prodId).orElseThrow();
        // Simula o Administrador B carregando o mesmo produto na dele
        Produto adminB = produtoService.buscarPorId(prodId).orElseThrow();

        assertEquals(originalVersion, adminA.getVersion());
        assertEquals(originalVersion, adminB.getVersion());

        // Administrador B salva primeiro, atualizando o preço e incrementando a versão
        adminB.setPreco(new BigDecimal("5200.00"));
        Produto adminBSalvo = produtoService.salvar(adminB);
        assertEquals(originalVersion + 1, adminBSalvo.getVersion());

        // Administrador A tenta salvar em seguida com a versão antiga
        adminA.setNome("Notebook Gamer Pro Editado");
        
        // Deve lançar a exceção de negócio ConflitoConcorrenciaException
        assertThrows(ConflitoConcorrenciaException.class, () -> {
            produtoService.salvar(adminA);
        });

        // Verifica que as alterações do Administrador A não foram aplicadas (Rollback)
        Produto noBanco = produtoRepository.findById(prodId).orElseThrow();
        assertEquals(new BigDecimal("5200.00"), noBanco.getPreco()); // Mantém preço salvo pelo B
        assertEquals("Notebook Gamer Pro", noBanco.getNome()); // Nome de A não persistiu
        assertEquals(adminBSalvo.getVersion(), noBanco.getVersion()); // Versão continua a do B
    }

    @Test
    void testAtualizacaoPrecosLote_ComSucessoESimulacaoDeFalhaIndividual() {
        // Arrange
        Categoria cat = new Categoria();
        cat.setNome("Livros Concorrência");
        cat = categoriaRepository.save(cat);

        // Cria 3 produtos na mesma categoria
        Produto p1 = new Produto();
        p1.setNome("Livro A");
        p1.setPreco(new BigDecimal("100.00"));
        p1.setEstoque(10);
        p1.setCategoria(cat);
        p1 = produtoService.salvar(p1);

        Produto p2 = new Produto();
        p2.setNome("Livro B");
        p2.setPreco(new BigDecimal("200.00"));
        p2.setEstoque(10);
        p2.setCategoria(cat);
        p2 = produtoService.salvar(p2);

        Produto p3 = new Produto();
        p3.setNome("Livro C");
        p3.setPreco(new BigDecimal("300.00"));
        p3.setEstoque(10);
        p3.setCategoria(cat);
        p3 = produtoService.salvar(p3);

        // Ativa a simulação de delay para podermos simular uma modificação concorrente no meio do lote
        ProdutoService.simularDelayParaConcorrencia = true;

        // Executa atualização em lote de preços em uma thread separada para podermos interrompê-la concorrentemente
        final Long categoriaId = cat.getId();
        java.util.concurrent.CompletableFuture<BatchUpdateResult> future = java.util.concurrent.CompletableFuture.supplyAsync(() -> 
            produtoService.atualizarPrecos(categoriaId, new java.math.BigDecimal("1.10"))
        );

        // Aguarda 4000ms para garantir que o lote começou e a thread está parada simulando delay no produto "Livro B"
        try {
            Thread.sleep(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Modifica concorrentemente o Livro B no banco (aumentando sua versão)
        Produto p2ModificadoPorOutro = produtoRepository.findById(p2.getId()).orElseThrow();
        p2ModificadoPorOutro.setPreco(new BigDecimal("250.00"));
        produtoRepository.saveAndFlush(p2ModificadoPorOutro); // Versão de p2 no banco agora subiu

        // Aguarda a finalização do processamento em lote
        BatchUpdateResult result = future.join();
        
        // Desativa a simulação de delay
        ProdutoService.simularDelayParaConcorrencia = false;

        // Assert
        assertEquals(3, result.processados());
        assertEquals(2, result.atualizados());
        assertEquals(1, result.falhas());
        assertEquals(1, result.detalhesFalhas().size());
        assertEquals(p2.getId(), result.detalhesFalhas().get(0).produtoId());
        assertTrue(result.detalhesFalhas().get(0).motivo().contains("Conflito de concorrência"));

        // Valida preços finais no banco
        Produto p1Final = produtoRepository.findById(p1.getId()).orElseThrow();
        Produto p2Final = produtoRepository.findById(p2.getId()).orElseThrow();
        Produto p3Final = produtoRepository.findById(p3.getId()).orElseThrow();

        assertEquals(new BigDecimal("110.00"), p1Final.getPreco());
        assertEquals(new BigDecimal("250.00"), p2Final.getPreco()); // Preço do p2 continuou o modificado concorrentemente
        assertEquals(new BigDecimal("330.00"), p3Final.getPreco());
    }
}
