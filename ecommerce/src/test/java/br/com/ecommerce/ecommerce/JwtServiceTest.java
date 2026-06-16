package br.com.ecommerce.ecommerce;

import br.com.ecommerce.ecommerce.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Classe de teste unitário para validar as operações do JwtService.
 * 
 * Explicações para os alunos:
 * 1. @SpringBootTest: Inicializa o contexto completo do Spring Boot para que possamos testar
 *    a injeção de dependência e carregar as propriedades da aplicação (como jwt.secret).
 * 2. padrão AAA (Arrange, Act, Assert):
 *    - Arrange (Preparar): Criamos um objeto UserDetails fictício para simular o usuário logado.
 *    - Act (Agir): Invocamos os métodos de geração e validação de tokens do JwtService.
 *    - Assert (Verificar): Comparamos os resultados obtidos com as expectativas usando asserções (JUnit 5).
 */
@SpringBootTest
class JwtServiceTest {

    @Autowired
    private JwtService jwtService;

    @Test
    void deveGerarEValidarTokenComSucesso() {
        // Arrange (Preparar)
        UserDetails user = User.builder()
                .username("teste@techstore.com")
                .password("senhaCriptografada")
                .roles("CLIENTE")
                .build();

        // Act (Agir)
        String token = jwtService.gerarToken(user);
        boolean valido = jwtService.isTokenValido(token, user);
        String usernameExtraido = jwtService.extrairUsername(token);

        // Assert (Verificar)
        assertNotNull(token, "O token gerado não deve ser nulo.");
        assertTrue(valido, "O token gerado deve ser considerado válido para o usuário correspondente.");
        assertEquals("teste@techstore.com", usernameExtraido, "O e-mail extraído do token deve corresponder ao e-mail original do usuário.");
    }
}
