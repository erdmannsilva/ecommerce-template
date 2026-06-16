package br.com.ecommerce.ecommerce.repository;

import br.com.ecommerce.ecommerce.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Interface Repository para operações de persistência da entidade Usuario.
 * 
 * Explicações para os alunos:
 * 1. JpaRepository: Ao herdar de JpaRepository<Usuario, Long>, o Spring Data JPA gera automaticamente
 *    em tempo de execução toda a implementação para operações CRUD (save, delete, findById, etc.).
 * 2. findByEmail: Método de consulta customizado estruturado com base nas Query Methods do Spring Data.
 *    O Spring interpreta o nome do método "findByEmail" e cria automaticamente a query:
 *    "SELECT u FROM Usuario u WHERE u.email = :email".
 * 3. Optional: O uso de Optional ajuda a evitar NullPointerException (NPE) quando um e-mail não cadastrado
 *    for consultado, permitindo o uso de tratamento funcional com metodos como orElseThrow().
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);
}
