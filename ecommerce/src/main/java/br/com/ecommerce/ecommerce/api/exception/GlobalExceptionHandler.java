package br.com.ecommerce.ecommerce.api.exception;

import br.com.ecommerce.ecommerce.exception.EstoqueInsuficienteException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manipulador Global de Exceções da API RESTful (Aula 5, Slide 30).
 * Captura exceções lançadas nos controladores REST e retorna payloads JSON padronizados,
 * garantindo que o cliente da API receba mensagens de erro legíveis e estruturadas em vez de stacktraces do servidor.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Representação padrão para erros comuns de API (Aula 5, Slide 30)
    public record ErrorResponse(
        String error,
        String message,
        int status,
        LocalDateTime timestamp
    ) {}

    // Detalhe de erro de validação de campo para o cliente (Bean Validation - Aula 5, Slide 27)
    public record ValidationErrorResponse(
        String error,
        String message,
        int status,
        LocalDateTime timestamp,
        List<FieldErrorDetail> fields
    ) {}

    public record FieldErrorDetail(
        String field,
        String message
    ) {}

    /**
     * Captura erros de validação do Bean Validation (@Valid no @RequestBody).
     * Retorna HTTP 400 Bad Request contendo uma lista detalhada com cada campo que falhou na validação.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        List<FieldErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDetail(error.getField(), error.getDefaultMessage()))
                .collect(Collectors.toList());

        ValidationErrorResponse response = new ValidationErrorResponse(
                "Erro de Validação",
                "Alguns campos enviados no corpo da requisição possuem dados incorretos.",
                HttpStatus.BAD_REQUEST.value(),
                LocalDateTime.now(),
                details
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Captura exceções de regras de negócios, argumentos ilegais e validações customizadas dos serviços.
     * Retorna HTTP 400 Bad Request com uma resposta estruturada de erro.
     */
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<ErrorResponse> handleBusinessExceptions(RuntimeException ex) {
        ErrorResponse response = new ErrorResponse(
                "Regra de Negócio Violada",
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Captura erros de estoque insuficiente durante o checkout (regras de transação atômica da Aula 2).
     * Retorna HTTP 409 Conflict.
     */
    @ExceptionHandler(EstoqueInsuficienteException.class)
    public ResponseEntity<ErrorResponse> handleEstoqueInsuficiente(EstoqueInsuficienteException ex) {
        ErrorResponse response = new ErrorResponse(
                "Estoque Insuficiente",
                ex.getMessage(),
                HttpStatus.CONFLICT.value(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Captura erros de conflito de concorrência (Aula 6).
     * Retorna HTTP 409 Conflict.
     */
    @ExceptionHandler(br.com.ecommerce.ecommerce.exception.ConflitoConcorrenciaException.class)
    public ResponseEntity<ErrorResponse> handleConflitoConcorrencia(br.com.ecommerce.ecommerce.exception.ConflitoConcorrenciaException ex) {
        ErrorResponse response = new ErrorResponse(
                "Conflito de Concorrência",
                ex.getMessage(),
                HttpStatus.CONFLICT.value(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }    /**
     * Captura exceções de Acesso Negado (HTTP 403 Forbidden).
     * Disparado quando um usuário autenticado tenta acessar um recurso para o qual não tem autorização.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        ErrorResponse response = new ErrorResponse(
                "Acesso Negado",
                "Você não tem permissão para acessar este recurso.",
                HttpStatus.FORBIDDEN.value(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Captura exceções de Credenciais Inválidas (HTTP 401 Unauthorized).
     * Disparado quando o e-mail ou a senha informados estão incorretos no login.
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        ErrorResponse response = new ErrorResponse(
                "Credenciais Inválidas",
                "E-mail ou senha incorretos.",
                HttpStatus.UNAUTHORIZED.value(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    /**
     * Captura qualquer outra exceção não tratada especificamente no servidor.
     * Retorna HTTP 500 Internal Server Error (Aula 5, Slide 29) de forma limpa e segura.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        ErrorResponse response = new ErrorResponse(
                "Erro Interno do Servidor",
                "Ocorreu um erro inesperado no servidor. Por favor, contate o administrador do sistema. Detalhes: " + ex.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
