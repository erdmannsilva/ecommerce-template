package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.dto.ProdutoDTO;
import br.com.ecommerce.ecommerce.model.Categoria;
import br.com.ecommerce.ecommerce.model.Produto;
import br.com.ecommerce.ecommerce.service.CategoriaService;
import br.com.ecommerce.ecommerce.service.ProdutoService;
import br.com.ecommerce.ecommerce.api.exception.ApiError;
import br.com.ecommerce.ecommerce.api.exception.ApiValidationError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Operações de CRUD e atualização em lote de produtos no catálogo")
@SecurityRequirement(name = "bearerAuth")
public class ProductRestController {

    private final ProdutoService produtoService;
    private final CategoriaService categoriaService;

    // Injeção via Construtor
    public ProductRestController(ProdutoService produtoService, CategoriaService categoriaService) {
        this.produtoService = produtoService;
        this.categoriaService = categoriaService;
    }

    /**
     * GET /api/products : Listar todos os produtos de forma paginada.
     */
    @GetMapping
    @Operation(summary = "Listar produtos paginados", description = "Retorna uma página contendo a lista de produtos. Permite ordenação e paginação via parâmetros do Spring Pageable.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Produtos listados com sucesso."),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Page<ProdutoDTO>> listarPaginado(Pageable pageable) {
        Page<Produto> page = produtoService.listarPaginado(pageable);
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
     * GET /api/products/{id} : Buscar produto por ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar produto por ID", description = "Retorna os detalhes de um produto específico com base no ID fornecido.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Produto encontrado com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProdutoDTO.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado com o ID fornecido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ProdutoDTO> buscarPorId(
            @Parameter(description = "ID do produto a ser buscado", required = true)
            @PathVariable Long id) {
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
     * POST /api/products : Criar novo produto com validação.
     */
    @PostMapping
    @Operation(summary = "Criar novo produto", description = "Cria um novo produto a partir do corpo enviado e associa à categoria fornecida. Retorna a URI correspondente no cabeçalho 'Location'.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Produto criado com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProdutoDTO.class))),
        @ApiResponse(responseCode = "400", description = "Corpo da requisição inválido ou erro de validação (ex: preço/estoque negativo).",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ProdutoDTO> criar(@Valid @RequestBody ProdutoDTO dto) {
        Categoria categoria = categoriaService.buscarPorId(dto.categoriaId())
                .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada com o ID: " + dto.categoriaId()));

        Produto produto = new Produto();
        produto.setNome(dto.nome());
        produto.setDescricao(dto.descricao());
        produto.setPreco(dto.preco());
        produto.setEstoque(dto.estoque());
        produto.setCategoria(categoria);

        Produto salvo = produtoService.salvar(produto);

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
     * PUT /api/products/{id} : Atualizar produto completamente.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Atualizar produto por ID", description = "Atualiza os dados de um produto existente com base no ID fornecido, validando campos obrigatórios e aplicando controle de concorrência otimista (Lock Version).")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Produto atualizado com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProdutoDTO.class))),
        @ApiResponse(responseCode = "400", description = "Corpo da requisição ou ID fornecidos são inválidos.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado com o ID fornecido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "409", description = "Conflito de concorrência otimista (o registro foi modificado por outra transação).",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ProdutoDTO> atualizar(
            @Parameter(description = "ID do produto a ser atualizado", required = true)
            @PathVariable Long id, 
            @Valid @RequestBody ProdutoDTO dto) {
        return produtoService.buscarPorId(id)
                .map(existente -> {
                    Categoria categoria = categoriaService.buscarPorId(dto.categoriaId())
                            .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada com o ID: " + dto.categoriaId()));

                    existente.setNome(dto.nome());
                    existente.setDescricao(dto.descricao());
                    existente.setPreco(dto.preco());
                    existente.setEstoque(dto.estoque());
                    existente.setCategoria(categoria);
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
     * DELETE /api/products/{id} : Remover produto.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover produto por ID", description = "Remove permanentemente um produto do catálogo caso exista e não possua vínculos com itens de pedidos realizados.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Produto excluído com sucesso."),
        @ApiResponse(responseCode = "400", description = "O produto não pode ser excluído devido à integridade referencial.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado com o ID fornecido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Void> excluir(
            @Parameter(description = "ID do produto a ser excluído", required = true)
            @PathVariable Long id) {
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
     * POST /api/products/atualizar-precos : Atualizar preços em lote por categoria.
     */
    @PostMapping("/atualizar-precos")
    @Operation(summary = "Atualizar preços em lote", description = "Aplica um multiplicador multiplicando todos os preços de produtos vinculados a uma categoria específica.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Preços atualizados com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = br.com.ecommerce.ecommerce.dto.BatchUpdateResult.class))),
        @ApiResponse(responseCode = "400", description = "Categoria inválida ou fator de multiplicação resultaria em valor negativo.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<br.com.ecommerce.ecommerce.dto.BatchUpdateResult> atualizarPrecos(
            @Parameter(description = "ID da categoria que terá os produtos reajustados", required = true)
            @RequestParam Long categoriaId,
            @Parameter(description = "Fator multiplicador do reajuste (ex: 1.10 para +10%)", required = true)
            @RequestParam java.math.BigDecimal fator) {
        br.com.ecommerce.ecommerce.dto.BatchUpdateResult result = produtoService.atualizarPrecos(categoriaId, fator);
        return ResponseEntity.ok(result);
    }
}
