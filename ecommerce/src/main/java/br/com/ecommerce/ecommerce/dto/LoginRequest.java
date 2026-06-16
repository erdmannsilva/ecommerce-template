package br.com.ecommerce.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO (Data Transfer Object) para capturar a requisição de Login e Registro.
 * 
 * Explicações para os alunos:
 * 1. Java Records (Java 14+): Uma forma compacta e moderna de definir classes de dados imutáveis.
 *    O compilador cria automaticamente os campos privados e finais, construtor completo,
 *    getters (acessores com os mesmos nomes dos atributos, ex: req.email()), equals, hashCode e toString.
 * 2. Validações: Utilizamos anotações do Bean Validation (@NotBlank, @Email, @Size) para garantir
 *    a integridade dos dados antes mesmo que eles cheguem às regras de negócio.
 */
public record LoginRequest(
    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Por favor, forneça um endereço de e-mail válido.")
    String email,

    @NotBlank(message = "A senha é obrigatória.")
    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres.")
    String senha
) {}
