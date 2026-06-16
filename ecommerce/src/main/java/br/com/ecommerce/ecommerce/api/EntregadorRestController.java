package br.com.ecommerce.ecommerce.api;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * Controlador RESTful para operações de entregadores sob '/api/entregador'.
 * Totalmente restrito a usuários com perfil de entregador (ROLE_ENTREGADOR) ou administradores.
 * 
 * Explicações para os alunos:
 * 1. @RestController e @RequestMapping("/api/entregador"): Define o endpoint REST.
 * 2. @PreAuthorize("hasRole('ENTREGADOR')"): Aplica a regra para garantir que apenas entregadores cadastrados
 *    consigam consultar as rotas de entrega.
 * 3. Principal: Injetamos o principal para capturar o e-mail do entregador logado e poder filtrar ou registrar logs de auditoria.
 */
@RestController
@RequestMapping("/api/entregador")
@PreAuthorize("hasRole('ENTREGADOR')")
public class EntregadorRestController {

    /**
     * GET /api/entregador/rotas : Simula o retorno das rotas de entrega atribuídas ao entregador logado.
     */
    @GetMapping("/rotas")
    public ResponseEntity<?> listarRotasDeEntrega(Principal principal) {
        String emailEntregador = principal.getName();
        
        // Simulação de dados de entrega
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
