package br.com.ecommerce.ecommerce.dto;

/**
 * DTO (Data Transfer Object) para retornar o Token JWT gerado após a autenticação bem-sucedida.
 * 
 * Explicações para os alunos:
 * 1. O cliente (ex: React, Angular, Vue, Postman) fará uma requisição de login enviando as credenciais.
 * 2. Se a autenticação for bem-sucedida, o backend gerará um token JWT e o enviará empacotado neste DTO.
 * 3. O cliente deve armazenar este token (por exemplo, na memória ou em um cookie seguro) e enviá-lo
 *    no cabeçalho 'Authorization: Bearer <token>' nas próximas requisições HTTP para endpoints protegidos.
 */
public record AuthResponse(
    String token
) {}
