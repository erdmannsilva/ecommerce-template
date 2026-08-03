package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.model.Usuario;
import br.com.ecommerce.ecommerce.repository.UsuarioRepository;
import br.com.ecommerce.ecommerce.api.exception.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration", description = "Operações administrativas restritas a usuários com perfil de administrador (ROLE_ADMIN)")
@SecurityRequirement(name = "bearerAuth")
public class AdminRestController {

    private final UsuarioRepository usuarioRepository;

    // Injeção via construtor
    public AdminRestController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * GET /api/admin/users : Lista todos os usuários do sistema.
     */
    @GetMapping("/users")
    @Operation(summary = "Listar todos os usuários", description = "Retorna uma lista completa de todos os usuários registrados no sistema. Requer autenticação de administrador.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Lista de usuários recuperada com sucesso."),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Acesso proibido. Requer privilégios de administrador (ROLE_ADMIN).",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<List<Usuario>> listarUsuarios() {
        return ResponseEntity.ok(usuarioRepository.findAll());
    }

    /**
     * DELETE /api/admin/users/{id} : Deleta um usuário do sistema pelo ID.
     */
    @DeleteMapping("/users/{id}")
    @Operation(summary = "Excluir usuário", description = "Remove permanentemente um usuário do banco de dados a partir do ID informado. Requer privilégios de administrador.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Usuário excluído com sucesso."),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Acesso proibido. Requer privilégios de administrador (ROLE_ADMIN).",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado com o ID especificado.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<?> deletarUsuario(
            @Parameter(description = "ID do usuário a ser excluído", required = true) 
            @PathVariable Long id) {
        if (!usuarioRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        usuarioRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
