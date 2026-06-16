package br.com.ecommerce.ecommerce.config;

import br.com.ecommerce.ecommerce.service.JpaUserDetailsService;
import br.com.ecommerce.ecommerce.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/**
 * Filtro de segurança customizado executado uma vez a cada requisição HTTP recebida.
 * É responsável por interceptar a requisição, ler e validar o token JWT, e registrar o usuário autenticado no contexto do Spring.
 * 
 * Explicações para os alunos:
 * 1. @Component: Registra o filtro como um componente gerenciado pelo Spring.
 * 2. OncePerRequestFilter: Classe base do Spring Web que garante que o filtro seja invocado apenas uma vez por requisição.
 * 3. Cabeçalho Authorization: O cliente envia o token no formato "Bearer <token>". O filtro verifica a existência
 *    desse cabeçalho e se ele começa com o prefixo "Bearer ".
 * 4. Extração do Username: Se o cabeçalho for válido, o filtro remove o prefixo "Bearer " (os primeiros 7 caracteres)
 *    para extrair o token puro e obter o e-mail do usuário.
 * 5. SecurityContextHolder: É onde o Spring Security armazena os detalhes de quem está autenticado no momento.
 *    Se o contexto estiver vazio (`getAuthentication() == null`), o filtro busca o usuário no banco de dados e valida o token.
 * 6. UsernamePasswordAuthenticationToken: Se o token for válido, criamos um token de autenticação contendo
 *    o usuário (`UserDetails`) e suas permissões (`getAuthorities()`). Esse objeto de autenticação é então definido
 *    no contexto de segurança do Spring, liberando o acesso às rotas correspondentes.
 * 7. chain.doFilter: Propaga a execução da requisição para os próximos filtros do Spring Security (como filtros de autorização).
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final JpaUserDetailsService userDetailsService;

    // Injeção via construtor
    public JwtAuthFilter(JwtService jwtService, JpaUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        // 1. Obtém o cabeçalho Authorization da requisição HTTP
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        // 2. Valida se o cabeçalho foi enviado e se começa com "Bearer "
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Extrai o token JWT (desconsidera os 7 primeiros caracteres: "Bearer ")
        jwt = authHeader.substring(7);
        
        try {
            // 4. Extrai o username (e-mail) do token
            userEmail = jwtService.extrairUsername(jwt);

            // 5. Se o e-mail for extraído e o usuário ainda não estiver autenticado no contexto
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // 6. Valida se o token pertence ao usuário e se não expirou
                if (jwtService.isTokenValido(jwt, userDetails)) {
                    // Cria o token de autenticação preenchido com as permissões do usuário
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    
                    // Vincula detalhes da requisição Web ao token de autenticação
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    
                    // Define o usuário como autenticado no Spring Security
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            // Caso ocorra qualquer erro no parsing ou validação do token (token inválido/expirado),
            // não populamos o contexto de segurança. O Spring Security negará o acesso automaticamente nas rotas protegidas.
        }

        // Continua a requisição para a cadeia de filtros
        filterChain.doFilter(request, response);
    }
}
