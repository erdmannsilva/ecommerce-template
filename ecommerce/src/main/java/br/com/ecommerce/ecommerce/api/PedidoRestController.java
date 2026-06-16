package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.model.Pedido;
import br.com.ecommerce.ecommerce.service.PedidoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

/**
 * Controlador RESTful para operações com pedidos sob '/api/pedido'.
 * Este controller é totalmente protegido por autenticação (Slide 11/17)
 * e demonstra segurança baseada em anotações (@PreAuthorize) e verificação de ownership (Slide 31).
 * 
 * Explicações para os alunos:
 * 1. @RestController e @RequestMapping("/api/pedido"): Define o endpoint REST.
 * 2. Segurança no SecurityConfig: Esse caminho exige autenticação de qualquer perfil (CLIENTE, ENTREGADOR, ADMIN).
 * 3. @PreAuthorize("hasRole('CLIENTE')"): Anotação que ativa verificação de autorização a nível de método (Slide 17/18).
 *    Apenas usuários com a autoridade 'ROLE_CLIENTE' podem criar novos pedidos.
 * 4. Verificação de Ownership (Slide 30/31): Injetamos o parâmetro `Principal` do Java Security, que contém a identidade
 *    do usuário atualmente logado (e-mail).
 *    Ao buscar o pedido pelo ID, comparamos o e-mail do cliente do pedido com o e-mail do usuário autenticado.
 *    Se forem diferentes, lançamos uma `AccessDeniedException` para impedir a exposição de dados de terceiros.
 *    Adicionalmente, permitimos que usuários com perfil ADMIN visualizem qualquer pedido.
 */
@RestController
@RequestMapping("/api/pedido")
public class PedidoRestController {

    private final PedidoService pedidoService;

    // Injeção via construtor
    public PedidoRestController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /**
     * GET /api/pedido/{id} : Retorna os detalhes de um pedido.
     * Restringe a visualização apenas ao dono do pedido (ownership) ou administradores (ADMIN).
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> verPedido(@PathVariable Long id, Principal principal) {
        // 1. Busca o pedido no banco
        Pedido pedido = pedidoService.buscarPorId(id)
                .orElse(null);

        if (pedido == null) {
            return ResponseEntity.notFound().build();
        }

        // 2. Validação de Ownership (Slide 31)
        String emailUsuarioLogado = principal.getName();
        String emailClienteDoPedido = pedido.getCliente().getEmail();

        // Verifica se o usuário autenticado possui a role ADMIN
        boolean isAdmin = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        // Se não for o dono do pedido e não for ADMIN, nega o acesso
        if (!emailClienteDoPedido.equals(emailUsuarioLogado) && !isAdmin) {
            throw new AccessDeniedException("Você não tem permissão para acessar os detalhes deste pedido.");
        }

        // 3. Retorna os detalhes do pedido
        return ResponseEntity.ok(pedido);
    }

    /**
     * DTO de exemplo para a criação de pedidos via API REST.
     */
    public record NovoPedidoRequest(Long clienteId, Long produtoId, int quantidade) {}

    /**
     * POST /api/pedido : Cria um novo pedido.
     * Restrito apenas a usuários com o perfil CLIENTE usando @PreAuthorize.
     */
    @PostMapping
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<String> criarPedido(@RequestBody NovoPedidoRequest request) {
        // Simulação de criação com base na autorização bem-sucedida do método
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(String.format("Pedido criado com sucesso para o cliente %d!", request.clienteId()));
    }
}
