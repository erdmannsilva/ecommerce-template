package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.dto.AuthResponse;
import br.com.ecommerce.ecommerce.dto.LoginRequest;
import br.com.ecommerce.ecommerce.model.Usuario;
import br.com.ecommerce.ecommerce.repository.UsuarioRepository;
import br.com.ecommerce.ecommerce.service.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador RESTful para operações públicas de autenticação (Login e Registro).
 * Mapeado sob '/api/auth'.
 * 
 * Explicações para os alunos:
 * 1. @RestController: Define que os métodos desta classe retornam dados diretamente no corpo da resposta (geralmente JSON).
 * 2. @RequestMapping("/api/auth"): Prefixo comum para todas as rotas definidas neste controlador.
 * 3. /register: Endpoint público para novos usuários se cadastrarem. Por padrão, registramos com a role "ROLE_CLIENTE"
 *    e criptografamos a senha usando o PasswordEncoder injetado (que configuramos como BCrypt).
 * 4. /login: Endpoint público onde o usuário envia e-mail e senha. 
 *    - O `AuthenticationManager` do Spring Security é chamado para processar a autenticação. Ele usa o nosso
 *      `JpaUserDetailsService` para buscar o e-mail no banco e compara as senhas (comparando a senha limpa enviada
 *      com o hash BCrypt salvo).
 *    - Se as credenciais estiverem corretas, recuperamos o `UserDetails` (principal), geramos o token JWT usando
 *      o `JwtService` e retornamos o token encapsulado no DTO `AuthResponse` com HTTP 200 OK.
 *    - Se as credenciais estiverem incorretas, uma exceção `BadCredentialsException` é lançada automaticamente e tratada
 *      pelo nosso GlobalExceptionHandler.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    // Injeção via construtor
    public AuthController(AuthenticationManager authManager, JwtService jwtService, 
                          UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.authManager = authManager;
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Endpoint para autenticação de usuários.
     * Retorna o token JWT se as credenciais forem válidas.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        // 1. Cria um token de autenticação não verificado com e-mail e senha informados
        UsernamePasswordAuthenticationToken authInputToken = 
                new UsernamePasswordAuthenticationToken(req.email(), req.senha());
        
        // 2. Solicita ao AuthenticationManager a validação das credenciais
        Authentication authentication = authManager.authenticate(authInputToken);

        // 3. Recupera o principal (UserDetails) retornado em caso de sucesso
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        
        // 4. Gera o token JWT para o usuário autenticado
        String token = jwtService.gerarToken(userDetails);

        // 5. Retorna o token encapsulado em AuthResponse
        return ResponseEntity.ok(new AuthResponse(token));
    }

    /**
     * Endpoint para registro de novos clientes.
     * Salva o novo usuário com a senha criptografada e role padrão CLIENTE.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody LoginRequest req) {
        // Valida se o e-mail já está em uso
        if (usuarioRepository.findByEmail(req.email()).isPresent()) {
            throw new IllegalArgumentException("E-mail já está cadastrado no sistema.");
        }

        // Cria e salva o novo usuário
        Usuario novoUsuario = new Usuario();
        novoUsuario.setEmail(req.email());
        novoUsuario.setSenha(passwordEncoder.encode(req.senha())); // Criptografa a senha com BCrypt!
        novoUsuario.setRole("ROLE_CLIENTE"); // Role padrão atribuída para o registro público
        novoUsuario.setAtivo(true);

        usuarioRepository.save(novoUsuario);

        // Retorna HTTP 201 Created
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
