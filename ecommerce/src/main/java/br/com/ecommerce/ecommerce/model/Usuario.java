package br.com.ecommerce.ecommerce.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidade JPA que representa os Usuários do sistema no banco de dados.
 * Esta classe armazena as credenciais de autenticação (e-mail e senha) e
 * a role associada para o controle de autorização (RBAC - Role-Based Access Control).
 * 
 * Explicações para os alunos:
 * 1. @Entity: Indica que esta classe é uma entidade JPA mapeada para uma tabela no banco de dados.
 * 2. @Data: Anotação do Lombok que gera automaticamente getters, setters, toString, equals e hashCode.
 * 3. @NoArgsConstructor / @AllArgsConstructor: Geram os construtores padrão (sem argumentos) e completo (com todos os argumentos).
 * 4. Controle de Acesso: A senha deve sempre ser armazenada como um hash seguro (ex: BCrypt), nunca em texto plano.
 * 5. Roles: Para o funcionamento correto das verificações do Spring Security (como hasRole('ADMIN')),
 *    o valor salvo no banco de dados DEVE conter o prefixo "ROLE_". Por exemplo: "ROLE_ADMIN", "ROLE_CLIENTE", "ROLE_ENTREGADOR".
 */
@Entity
@Table(name = "usuario")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @Column(nullable = false)
    private String senha; // Armazenará o hash da senha gerado pelo BCrypt

    @Column(nullable = false, length = 50)
    private String role; // Exemplo: "ROLE_CLIENTE", "ROLE_ENTREGADOR", "ROLE_ADMIN"

    @Column(nullable = false)
    private boolean ativo = true; // Permite desativar a conta do usuário caso necessário (status de conta)
}
