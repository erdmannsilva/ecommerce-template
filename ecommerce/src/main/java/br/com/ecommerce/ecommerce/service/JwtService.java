package br.com.ecommerce.ecommerce.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import java.security.Key;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

/**
 * Serviço responsável por toda a lógica de criação, extração e validação de tokens JWT (JSON Web Tokens).
 * 
 * Explicações para os alunos:
 * 1. O que é JWT? É um padrão da indústria (RFC 7519) estruturado em três partes (Header.Payload.Signature) 
 *    que permite transmitir informações de forma compacta e segura como um objeto JSON.
 * 2. @Value: Injeta valores definidos no arquivo 'application.properties' (como a chave secreta e o tempo de expiração).
 * 3. Chave Secreta (Secret Key): Deve ter no mínimo 256 bits (32 caracteres) para o algoritmo HMAC-SHA256.
 *    Esta chave assina o token no backend, impedindo que o token seja adulterado por terceiros.
 * 4. Claims (Reivindicações): São as informações empacotadas no payload do token.
 *    No nosso caso, salvamos o e-mail como 'subject' (identificador) e as 'roles' (permissões) do usuário.
 * 5. Expiração: O token possui um tempo de vida finito (definido em milissegundos). Uma vez expirado, é considerado inválido.
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    /**
     * Obtém a chave de assinatura HMAC baseada nos bytes da chave secreta configurada.
     */
    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    /**
     * Gera um token JWT para um usuário autenticado.
     * Insere as claims de identificação (e-mail) e de autorização (roles).
     */
    public String gerarToken(UserDetails user) {
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return Jwts.builder()
                .setSubject(user.getUsername()) // Define o dono do token (username/e-mail)
                .claim("roles", roles)          // Claim personalizada para guardar as permissões (roles)
                .setIssuedAt(new Date())        // Timestamp de geração
                .setExpiration(new Date(System.currentTimeMillis() + expirationMs)) // Timestamp de expiração
                .signWith(getSigningKey(), SignatureAlgorithm.HS256) // Assina com a chave e o algoritmo HS256
                .compact();
    }

    /**
     * Extrai todas as claims (informações) contidas no payload do token JWT.
     */
    private Claims extrairTodasClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Extrai uma claim específica utilizando uma função resolvedora.
     */
    public <T> T extrairClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extrairTodasClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Extrai o e-mail (username) contido no campo 'subject' (sub) do token.
     */
    public String extrairUsername(String token) {
        return extrairClaim(token, Claims::getSubject);
    }

    /**
     * Extrai a data de expiração do token.
     */
    public Date extrairExpiracao(String token) {
        return extrairClaim(token, Claims::getExpiration);
    }

    /**
     * Verifica se o token está expirado.
     */
    private boolean isTokenExpirado(String token) {
        return extrairExpiracao(token).before(new Date());
    }

    /**
     * Valida o token comparando o username extraído com os dados do usuário atual
     * e verificando se o token ainda está dentro do prazo de validade.
     */
    public boolean isTokenValido(String token, UserDetails user) {
        final String username = extrairUsername(token);
        return (username.equals(user.getUsername()) && !isTokenExpirado(token));
    }
}
