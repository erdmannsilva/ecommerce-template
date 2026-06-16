package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.model.Usuario;
import br.com.ecommerce.ecommerce.repository.UsuarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Controlador RESTful para operações administrativas sob '/api/admin'.
 * Totalmente restrito a usuários com perfil administrativo (ROLE_ADMIN).
 * 
 * Explicações para os alunos:
 * 1. @RestController e @RequestMapping("/api/admin"): Define o endpoint REST.
 * 2. @PreAuthorize("hasRole('ADMIN')") a nível de classe (Slide 19): 
 *    - Quando colocamos a anotação @PreAuthorize na definição da classe, a restrição é aplicada automaticamente 
 *      a todos os métodos contidos nela. Qualquer requisição para listar ou deletar usuários exigirá que o token JWT
 *      pertenca a um usuário com a role "ROLE_ADMIN".
 *    - Isso evita a repetição da anotação em cada método individual, garantindo maior consistência e segurança.
 * 3. listarUsuarios: Permite ao administrador recuperar a lista completa de usuários cadastrados no banco de dados.
 * 4. deletarUsuario: Permite deletar um usuário pelo ID informado.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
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
    public ResponseEntity<List<Usuario>> listarUsuarios() {
        return ResponseEntity.ok(usuarioRepository.findAll());
    }

    /**
     * DELETE /api/admin/users/{id} : Deleta um usuário do sistema pelo ID.
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deletarUsuario(@PathVariable Long id) {
        if (!usuarioRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        usuarioRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
