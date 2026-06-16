package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.dto.CategoriaDTO;
import br.com.ecommerce.ecommerce.model.Categoria;
import br.com.ecommerce.ecommerce.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;

/**
 * Controlador RESTful para Categoria (Aula 5, Exercício Final - Slide 44).
 * Fornece endpoints sob '/api/categories' para operações de CRUD com paginação e DTOs.
 * Utiliza Injeção de Dependência recomendada via Construtor (Slide 11).
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryRestController {

    private final CategoriaService categoriaService;

    // Injeção via Construtor (Recomendado - Slide 11)
    public CategoryRestController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    /**
     * GET /api/categories : Listar todas as categorias com paginação (Slide 37/38/44).
     */
    @GetMapping
    public ResponseEntity<Page<CategoriaDTO>> listarPaginado(Pageable pageable) {
        Page<Categoria> page = categoriaService.listarPaginado(pageable);
        // Conversão de Entidade para DTO via Stream/Record (Slide 25)
        Page<CategoriaDTO> dtoPage = page.map(cat -> new CategoriaDTO(cat.getId(), cat.getNome()));
        return ResponseEntity.ok(dtoPage);
    }

    /**
     * GET /api/categories/{id} : Buscar categoria específica por ID (Slide 13/44).
     * Retorna 404 se não existir.
     */
    @GetMapping("/{id}")
    public ResponseEntity<CategoriaDTO> buscarPorId(@PathVariable Long id) {
        return categoriaService.buscarPorId(id)
                .map(cat -> ResponseEntity.ok(new CategoriaDTO(cat.getId(), cat.getNome())))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/categories : Criar nova categoria com validação e retorno de URI (Slide 14/28/29/44).
     * Retorna 201 Created com header Location direcionando para o recurso criado.
     */
    @PostMapping
    public ResponseEntity<CategoriaDTO> criar(@Valid @RequestBody CategoriaDTO dto) {
        Categoria categoria = new Categoria();
        categoria.setNome(dto.nome());
        
        Categoria salva = categoriaService.salvar(categoria);
        
        // Constrói o URI do cabeçalho 'Location' de forma dinâmica
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(salva.getId())
                .toUri();
                
        return ResponseEntity.created(location).body(new CategoriaDTO(salva.getId(), salva.getNome()));
    }

    /**
     * PUT /api/categories/{id} : Atualizar categoria completamente (Slide 15/44 - Bônus).
     */
    @PutMapping("/{id}")
    public ResponseEntity<CategoriaDTO> atualizar(@PathVariable Long id, @Valid @RequestBody CategoriaDTO dto) {
        return categoriaService.buscarPorId(id)
                .map(existente -> {
                    existente.setNome(dto.nome());
                    Categoria atualizada = categoriaService.salvar(existente);
                    return ResponseEntity.ok(new CategoriaDTO(atualizada.getId(), atualizada.getNome()));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DELETE /api/categories/{id} : Remover categoria (Slide 16/44).
     * Verifica se a categoria existe e se há dependências de produtos vinculados (Slide 44).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        if (categoriaService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        try {
            categoriaService.excluir(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            // Lança exceção de integridade que será capturada e traduzida pelo GlobalExceptionHandler
            throw new IllegalArgumentException("Esta categoria não pode ser excluída porque possui produtos associados a ela.");
        }
    }
}
