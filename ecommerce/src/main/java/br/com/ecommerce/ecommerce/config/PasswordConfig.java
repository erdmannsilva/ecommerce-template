package br.com.ecommerce.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Classe de configuração para expor o PasswordEncoder utilizado para hashing de senhas.
 * 
 * Explicações para os alunos:
 * 1. @Configuration: Indica ao Spring Boot que esta é uma classe de definição de configurações e beans.
 * 2. @Bean: Registra o método como gerenciado pelo Spring Container. Qualquer outra classe que precisar
 *    do `PasswordEncoder` poderá injetá-lo usando @Autowired ou via construtor.
 * 3. BCrypt: O BCryptPasswordEncoder implementa uma função de hashing de mão única forte e adaptativa,
 *    que inclui salt automático gerado aleatoriamente para cada hash. Isso protege contra ataques
 *    de dicionário e rainbow tables. Senhas nunca devem ser salvas no banco de dados em texto claro.
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
