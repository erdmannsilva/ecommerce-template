package br.com.ecommerce.ecommerce.config;

import br.com.ecommerce.ecommerce.service.JpaUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Classe principal de configuração de segurança da aplicação utilizando o Spring Security.
 * 
 * Explicações para os alunos:
 * 1. @Configuration: Registra a classe como fonte de beans para o Spring.
 * 2. @EnableWebSecurity: Habilita os recursos de segurança web do Spring Security.
 * 3. @EnableMethodSecurity: Permite a segurança a nível de método usando anotações como @PreAuthorize("hasRole('ADMIN')").
 * 4. SecurityFilterChain: Filtro central que intercepta todas as requisições HTTP e aplica as regras de segurança configuradas.
 * 5. CSRF (Cross-Site Request Forgery): Desabilitamos o CSRF porque nosso sistema usa APIs REST stateless baseadas em JWT,
 *    onde o token é enviado explicitamente em cada requisição e não há cookies de sessão envolvidos (Slide 32).
 * 6. Matchers de Autorização:
 *    - /api/auth/** (Registro e Login) e /h2-console/** são públicos (permitidos a todos).
 *    - /api/admin/** restritos apenas à role ADMIN.
 *    - /api/entregador/** restritos apenas à role ENTREGADOR.
 *    - /api/pedido/** restritos às roles CLIENTE, ENTREGADOR ou ADMIN.
 *    - Rotas do Thymeleaf (UI) e recursos estáticos são liberados para não quebrar a interface gráfica da aplicação.
 * 7. SessionCreationPolicy.STATELESS: Como estamos usando JWT, não queremos que o servidor guarde o estado da sessão 
 *    do usuário (sem JSESSIONID). Cada requisição HTTP deve conter o token JWT auto-contido para se autenticar.
 * 8. addFilterBefore: Registra o nosso filtro JwtAuthFilter antes do UsernamePasswordAuthenticationFilter padrão.
 * 9. Exposição do AuthenticationManager: Necessário no AuthController para realizar o processo de autenticação manual no login.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final JpaUserDetailsService userDetailsService;
    private final br.com.ecommerce.ecommerce.api.exception.CustomAuthenticationEntryPoint authEntryPoint;
    private final br.com.ecommerce.ecommerce.api.exception.CustomAccessDeniedHandler accessDeniedHandler;

    // Injeção via construtor
    public SecurityConfig(JwtAuthFilter jwtAuthFilter, 
                          JpaUserDetailsService userDetailsService,
                          br.com.ecommerce.ecommerce.api.exception.CustomAuthenticationEntryPoint authEntryPoint,
                          br.com.ecommerce.ecommerce.api.exception.CustomAccessDeniedHandler accessDeniedHandler) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.userDetailsService = userDetailsService;
        this.authEntryPoint = authEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, PasswordEncoder passwordEncoder) throws Exception {
        http
            // 1. Desabilita o CSRF, pois a API é stateless
            .csrf(csrf -> csrf.disable())
            
            // 2. Permite a exibição de frames para o H2 Console funcionar corretamente
            .headers(headers -> headers.frameOptions(frame -> frame.disable()))
            
            // 3. Configura as regras de autorização de rotas
            .authorizeHttpRequests(auth -> auth
                // Rotas públicas do Swagger UI e OpenAPI docs
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                // Endpoints de Observabilidade e Health Check do Actuator (Aula 10)
                .requestMatchers("/actuator/**").permitAll()

                // Rotas públicas de API e console do H2
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                
                // Recursos estáticos públicos (CSS, JS, Imagens, etc.)
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico", "/favicon.png").permitAll()
                
                // Regras de autorização por perfil (RBAC) para as rotas da API REST
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/entregador/**").hasRole("ENTREGADOR")
                .requestMatchers("/api/pedido/**").hasAnyRole("CLIENTE", "ENTREGADOR", "ADMIN")
                
                // Libera as rotas de visualização web do Thymeleaf da aplicação
                .requestMatchers("/", "/pedidos", "/checkout", "/checkout/**", "/produtos", "/categorias", "/dashboard").permitAll()
                
                // Qualquer outra requisição deve estar autenticada
                .anyRequest().authenticated()
            )
            
            // 4. Configura a gestão de sessão como STATELESS (sem estado)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            // 5. Configura o AuthenticationProvider personalizado que vincula o JpaUserDetailsService e o BCryptPasswordEncoder
            .authenticationProvider(authenticationProvider(passwordEncoder))
            
            // Exception handling personalizado para erros 401 e 403
            .exceptionHandling(eh -> eh
                .authenticationEntryPoint(authEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )

            // 6. Insere o filtro JWT antes do filtro padrão de autenticação do Spring Security
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    /**
     * Expondo o gerenciador de autenticação (AuthenticationManager) como um Bean
     * para que possamos utilizá-lo no AuthController para processar logins.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
