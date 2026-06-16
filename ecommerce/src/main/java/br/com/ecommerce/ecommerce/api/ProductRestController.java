package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.dto.ProdutoDTO;
import br.com.ecommerce.ecommerce.model.Categoria;
import br.com.ecommerce.ecommerce.model.Produto;
import br.com.ecommerce.ecommerce.service.CategoriaService;
import br.com.ecommerce.ecommerce.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;

/**
 * Controlador RESTful para Produto (Aula 5).
 * Fornece endpoints sob '/api/products' para operações completas de CRUD com paginação e DTOs.
 * Utiliza Injeção de Dependência recomendada via Construtor (Slide 11).
 */
@RestController
@RequestMapping("/api/products")
public class ProductRestController {

    private final ProdutoService produtoService;
    private final CategoriaService categoriaService;

    // Injeção via Construtor (Recomendado - Slide 11)
    public ProductRestController(ProdutoService produtoService, CategoriaService categoriaService) {
        this.produtoService = produtoService;
        this.categoriaService = categoriaService;
    }

    /**
     * GET /api/products : Listar todos os produtos de forma paginada (Slide 37/38).
     */
    @GetMapping
    public ResponseEntity<Page<ProdutoDTO>> listarPaginado(Pageable pageable) {
        Page<Produto> page = produtoService.listarPaginado(pageable);
        // Conversão de Entidade para DTO via Stream (Slide 25)
        Page<ProdutoDTO> dtoPage = page.map(p -> new ProdutoDTO(
                p.getId(),
                p.getNome(),
                p.getDescricao(),
                p.getPreco(),
                p.getEstoque(),
                p.getCategoria().getId(),
                p.getCategoria().getNome(),
                p.getVersion()
        ));
        return ResponseEntity.ok(dtoPage);
    }

    /**
     * GET /api/products/{id} : Buscar produto por ID (Slide 13).
     * Retorna 404 se não existir.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProdutoDTO> buscarPorId(@PathVariable Long id) {
        return produtoService.buscarPorId(id)
                .map(p -> ResponseEntity.ok(new ProdutoDTO(
                        p.getId(),
                        p.getNome(),
                        p.getDescricao(),
                        p.getPreco(),
                        p.getEstoque(),
                        p.getCategoria().getId(),
                        p.getCategoria().getNome(),
                        p.getVersion()
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/products : Criar novo produto com validação e cabeçalho Location (Slide 14/28/29).
     */
    @PostMapping
    public ResponseEntity<ProdutoDTO> criar(@Valid @RequestBody ProdutoDTO dto) {
        // Valida e recupera a Categoria correspondente no banco
        Categoria categoria = categoriaService.buscarPorId(dto.categoriaId())
                .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada com o ID: " + dto.categoriaId()));

        Produto produto = new Produto();
        produto.setNome(dto.nome());
        produto.setDescricao(dto.descricao());
        produto.setPreco(dto.preco());
        produto.setEstoque(dto.estoque());
        produto.setCategoria(categoria);

        Produto salvo = produtoService.salvar(produto);

        // Gera a URI do Location dinamicamente
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(salvo.getId())
                .toUri();

        ProdutoDTO responseDto = new ProdutoDTO(
                salvo.getId(),
                salvo.getNome(),
                salvo.getDescricao(),
                salvo.getPreco(),
                salvo.getEstoque(),
                salvo.getCategoria().getId(),
                salvo.getCategoria().getNome(),
                salvo.getVersion()
        );

        return ResponseEntity.created(location).body(responseDto);
    }

    /**
     * PUT /api/products/{id} : Atualizar produto completamente (Slide 15).
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProdutoDTO> atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoDTO dto) {
        return produtoService.buscarPorId(id)
                .map(existente -> {
                    // Valida e recupera a Categoria
                    Categoria categoria = categoriaService.buscarPorId(dto.categoriaId())
                            .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada com o ID: " + dto.categoriaId()));

                    existente.setNome(dto.nome());
                    existente.setDescricao(dto.descricao());
                    existente.setPreco(dto.preco());
                    existente.setEstoque(dto.estoque());
                    existente.setCategoria(categoria);
                    // IMPORTANTE: Seta a versão do DTO na entidade para que o JPA possa validar o conflito otimista
                    existente.setVersion(dto.version());

                    Produto atualizado = produtoService.salvar(existente);

                    ProdutoDTO responseDto = new ProdutoDTO(
                            atualizado.getId(),
                            atualizado.getNome(),
                            atualizado.getDescricao(),
                            atualizado.getPreco(),
                            atualizado.getEstoque(),
                            atualizado.getCategoria().getId(),
                            atualizado.getCategoria().getNome(),
                            atualizado.getVersion()
                    );
                    return ResponseEntity.ok(responseDto);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DELETE /api/products/{id} : Remover produto (Slide 16).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        if (produtoService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        try {
            produtoService.excluir(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            throw new IllegalArgumentException("Este produto não pode ser excluído porque está associado a itens de pedidos realizados.");
        }
    }

    /**
     * POST /api/products/atualizar-precos : Atualizar preços em lote por categoria (Desafio Avançado).
     */
    @PostMapping("/atualizar-precos")
    public ResponseEntity<br.com.ecommerce.ecommerce.dto.BatchUpdateResult> atualizarPrecos(
            @RequestParam Long categoriaId,
            @RequestParam java.math.BigDecimal fator) {
        br.com.ecommerce.ecommerce.dto.BatchUpdateResult result = produtoService.atualizarPrecos(categoriaId, fator);
        return ResponseEntity.ok(result);
    }
}
