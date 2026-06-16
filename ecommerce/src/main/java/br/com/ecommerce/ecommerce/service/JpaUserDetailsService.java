package br.com.ecommerce.ecommerce.service;

import br.com.ecommerce.ecommerce.model.Usuario;
import br.com.ecommerce.ecommerce.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Serviço que integra o nosso modelo de dados do usuário (JPA) ao mecanismo de autenticação do Spring Security.
 * Implementa a interface padrão UserDetailsService.
 * 
 * Explicações para os alunos:
 * 1. @Service: Marca esta classe como um componente de serviço gerenciado pelo Spring.
 * 2. UserDetailsService: É a interface central no Spring Security que carrega dados específicos do usuário.
 * 3. loadUserByUsername: Método chamado automaticamente pelo AuthenticationManager durante a validação das credenciais.
 *    No nosso sistema, usamos o e-mail como username do usuário.
 * 4. User.builder(): Classe utilitária do Spring Security para construir um objeto `UserDetails`.
 * 5. Roles: O builder do Spring Security espera a role sem o prefixo "ROLE_", pois ele o adicionará
 *    internamente de forma automática (ex: se passarmos "ADMIN", ele mapeia como "ROLE_ADMIN").
 *    Por isso, usamos `.replace("ROLE_", "")` para remover o prefixo que está persistido no banco de dados.
 */
@Service
public class JpaUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    // Injeção via construtor (Boa prática recomendada)
    public JpaUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Busca o usuário do banco pelo e-mail (username)
        Usuario usuario = usuarioRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado com o e-mail: " + username));

        // Verifica se a conta do usuário está ativa antes de construir o UserDetails
        if (!usuario.isAtivo()) {
            throw new UsernameNotFoundException("Conta de usuário desativada ou inativa.");
        }

        // Converte nosso modelo Usuario para o UserDetails do Spring Security
        return User.builder()
                .username(usuario.getEmail())
                .password(usuario.getSenha()) // O hash BCrypt salvo no banco
                .roles(usuario.getRole().replace("ROLE_", "")) // Remove "ROLE_" porque o builder adiciona automaticamente
                .build();
    }
}
