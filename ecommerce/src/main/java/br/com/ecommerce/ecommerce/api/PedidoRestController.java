package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.model.Pedido;
import br.com.ecommerce.ecommerce.service.PedidoService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/pedido")
@Tag(name = "Orders", description = "Operações para criação e rastreamento de pedidos de e-commerce")
@SecurityRequirement(name = "bearerAuth")
public class PedidoRestController {

    private final PedidoService pedidoService;

    // Injeção via construtor
    public PedidoRestController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /**
     * GET /api/pedido/{id} : Retorna os detalhes de um pedido.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Consultar pedido por ID", description = "Recupera os detalhes completos de um pedido específico. Apenas o cliente dono do pedido ou administradores (ADMIN) têm permissão de visualização.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Pedido recuperado com sucesso.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = Pedido.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Acesso proibido. O usuário autenticado não é o dono do pedido ou não é um administrador.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "404", description = "Pedido não encontrado com o ID especificado.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<?> verPedido(
            @Parameter(description = "ID do pedido a ser consultado", required = true)
            @PathVariable Long id, 
            @Parameter(hidden = true) Principal principal) {
        // 1. Busca o pedido no banco
        Pedido pedido = pedidoService.buscarPorId(id)
                .orElse(null);

        if (pedido == null) {
            return ResponseEntity.notFound().build();
        }

        // 2. Validação de Ownership
        String emailUsuarioLogado = principal.getName();
        String emailClienteDoPedido = pedido.getCliente().getEmail();

        boolean isAdmin = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!emailClienteDoPedido.equals(emailUsuarioLogado) && !isAdmin) {
            throw new AccessDeniedException("Você não tem permissão para acessar os detalhes deste pedido.");
        }

        return ResponseEntity.ok(pedido);
    }

    /**
     * DTO de exemplo para a criação de pedidos via API REST.
     */
    public record NovoPedidoRequest(
        @Schema(description = "ID do cliente que está realizando a compra", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Long clienteId, 
        
        @Schema(description = "ID do produto comprado", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Long produtoId, 
        
        @Schema(description = "Quantidade de itens comprados", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
        int quantidade
    ) {}

    /**
     * POST /api/pedido : Cria um novo pedido.
     */
    @PostMapping
    @PreAuthorize("hasRole('CLIENTE')")
    @Operation(summary = "Criar novo pedido", description = "Registra um novo pedido no sistema. Restrito a usuários com perfil de cliente (ROLE_CLIENTE).")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Pedido criado com sucesso."),
        @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos ou fora de estoque.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "401", description = "Não autenticado ou token inválido.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "403", description = "Acesso proibido. Apenas usuários com a role CLIENTE podem realizar pedidos.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<String> criarPedido(@RequestBody NovoPedidoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(String.format("Pedido criado com sucesso para o cliente %d!", request.clienteId()));
    }
}
