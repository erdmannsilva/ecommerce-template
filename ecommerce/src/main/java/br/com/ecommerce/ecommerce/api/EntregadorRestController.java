package br.com.ecommerce.ecommerce.api;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/entregador")
@PreAuthorize("hasRole('ENTREGADOR')")
@Tag(name = "Delivery", description = "Operações exclusivas de entregadores (ROLE_ENTREGADOR) para acompanhamento de rotas")
@SecurityRequirement(name = "bearerAuth")
public class EntregadorRestController {

    /**
     * GET /api/entregador/rotas : Simula o retorno das rotas de entrega atribuídas ao entregador logado.
     */
    @GetMapping("/rotas")
    @Operation(summary = "Listar rotas de entrega", description = "Retorna uma lista de todas as entregas pendentes ou a caminho atribuídas ao entregador autenticado. Requer o perfil ENTREGADOR.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Rotas listadas com sucesso."),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Acesso proibido. Requer privilégios de entregador (ROLE_ENTREGADOR).",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<?> listarRotasDeEntrega(@Parameter(hidden = true) Principal principal) {
        String emailEntregador = principal.getName();
        
        List<Map<String, Object>> rotas = List.of(
            Map.of("pedidoId", 1, "endereco", "Rua das Flores, 123", "status", "A caminho"),
            Map.of("pedidoId", 2, "endereco", "Av. Central, 456", "status", "Pendente")
        );

        Map<String, Object> response = Map.of(
            "entregador", emailEntregador,
            "rotas", rotas
        );

        return ResponseEntity.ok(response);
    }
}
