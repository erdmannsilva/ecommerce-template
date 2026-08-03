package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.dto.CategoriaDTO;
import br.com.ecommerce.ecommerce.model.Categoria;
import br.com.ecommerce.ecommerce.service.CategoriaService;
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
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Operações de CRUD para gerenciamento de categorias de produtos")
@SecurityRequirement(name = "bearerAuth")
public class CategoryRestController {

    private final CategoriaService categoriaService;

    // Injeção via Construtor
    public CategoryRestController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    /**
     * GET /api/categories : Listar todas as categorias com paginação.
     */
    @GetMapping
    @Operation(summary = "Listar categorias paginadas", description = "Retorna uma página contendo a lista de categorias. Permite ordenação e paginação via parâmetros do Spring Pageable.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Categorias listadas com sucesso."),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Page<CategoriaDTO>> listarPaginado(Pageable pageable) {
        Page<Categoria> page = categoriaService.listarPaginado(pageable);
        Page<CategoriaDTO> dtoPage = page.map(cat -> new CategoriaDTO(cat.getId(), cat.getNome()));
        return ResponseEntity.ok(dtoPage);
    }

    /**
     * GET /api/categories/{id} : Buscar categoria específica por ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar categoria por ID", description = "Retorna os detalhes de uma categoria específica com base no ID fornecido.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Categoria encontrada com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = CategoriaDTO.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada com o ID fornecido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<CategoriaDTO> buscarPorId(
            @Parameter(description = "ID da categoria a ser buscada", required = true)
            @PathVariable Long id) {
        return categoriaService.buscarPorId(id)
                .map(cat -> ResponseEntity.ok(new CategoriaDTO(cat.getId(), cat.getNome())))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/categories : Criar nova categoria com validação.
     */
    @PostMapping
    @Operation(summary = "Criar nova categoria", description = "Cria uma nova categoria a partir do corpo enviado. Retorna a URI correspondente no cabeçalho 'Location'.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Categoria criada com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = CategoriaDTO.class))),
        @ApiResponse(responseCode = "400", description = "Corpo da requisição inválido ou erro de validação.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<CategoriaDTO> criar(@Valid @RequestBody CategoriaDTO dto) {
        Categoria categoria = new Categoria();
        categoria.setNome(dto.nome());
        
        Categoria salva = categoriaService.salvar(categoria);
        
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(salva.getId())
                .toUri();
                
        return ResponseEntity.created(location).body(new CategoriaDTO(salva.getId(), salva.getNome()));
    }

    /**
     * PUT /api/categories/{id} : Atualizar categoria completamente.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Atualizar categoria", description = "Atualiza os dados de uma categoria existente com base no ID fornecido.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Categoria atualizada com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = CategoriaDTO.class))),
        @ApiResponse(responseCode = "400", description = "Corpo da requisição ou ID fornecidos são inválidos.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada com o ID fornecido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<CategoriaDTO> atualizar(
            @Parameter(description = "ID da categoria a ser atualizada", required = true)
            @PathVariable Long id, 
            @Valid @RequestBody CategoriaDTO dto) {
        return categoriaService.buscarPorId(id)
                .map(existente -> {
                    existente.setNome(dto.nome());
                    Categoria atualizada = categoriaService.salvar(existente);
                    return ResponseEntity.ok(new CategoriaDTO(atualizada.getId(), atualizada.getNome()));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DELETE /api/categories/{id} : Remover categoria.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover categoria por ID", description = "Exclui permanentemente uma categoria caso exista e não possua produtos associados.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Categoria excluída com sucesso."),
        @ApiResponse(responseCode = "400", description = "A categoria não pode ser excluída pois possui produtos associados.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Categoria não encontrada com o ID fornecido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Void> excluir(
            @Parameter(description = "ID da categoria a ser excluída", required = true)
            @PathVariable Long id) {
        if (categoriaService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        try {
            categoriaService.excluir(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            throw new IllegalArgumentException("Esta categoria não pode ser excluída porque possui produtos associados a ela.");
        }
    }
}
