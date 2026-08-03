package br.com.ecommerce.ecommerce.api;

import br.com.ecommerce.ecommerce.dto.AuthResponse;
import br.com.ecommerce.ecommerce.dto.LoginRequest;
import br.com.ecommerce.ecommerce.model.Usuario;
import br.com.ecommerce.ecommerce.repository.UsuarioRepository;
import br.com.ecommerce.ecommerce.service.JwtService;
import br.com.ecommerce.ecommerce.api.exception.ApiError;
import br.com.ecommerce.ecommerce.api.exception.ApiValidationError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Endpoints públicos para login de usuários e registro de novos clientes")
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
    @Operation(summary = "Realizar login", description = "Autentica o usuário no sistema a partir de e-mail e senha. Retorna um Token JWT em caso de sucesso.")
    @SecurityRequirement(name = "") // Endpoint público: remove o ícone de cadeado do Swagger
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Login realizado com sucesso. Retorna o Token JWT.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "400", description = "Dados de entrada mal formatados ou inválidos.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "401", description = "Credenciais inválidas (e-mail ou senha incorretos).",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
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
    @Operation(summary = "Registrar novo cliente", description = "Registra uma nova conta de usuário no sistema com perfil de cliente (ROLE_CLIENTE). A senha será armazenada de forma segura usando BCrypt.")
    @SecurityRequirement(name = "") // Endpoint público: remove o ícone de cadeado do Swagger
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Cliente registrado com sucesso."),
        @ApiResponse(responseCode = "400", description = "Dados enviados são inválidos ou e-mail já cadastrado.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiValidationError.class))),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor.",
                     content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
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
