package br.com.ecommerce.ecommerce.api.exception;

import br.com.ecommerce.ecommerce.exception.EstoqueInsuficienteException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manipulador Global de Exceções da API RESTful (Aula 8).
 * Captura exceções nos controladores REST e retorna payloads JSON padronizados usando ApiError e ApiValidationError.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Captura erros de validação do Bean Validation (@Valid no @RequestBody).
     * Retorna HTTP 400 Bad Request contendo uma lista detalhada com cada campo que falhou na validação.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiValidationError> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        
        List<ApiValidationError.FieldError> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiValidationError.FieldError(error.getField(), error.getDefaultMessage()))
                .collect(Collectors.toList());

        ApiValidationError response = new ApiValidationError(
                HttpStatus.BAD_REQUEST,
                "Erro de validação dos dados enviados",
                request.getRequestURI(),
                details
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Captura exceções de recurso não encontrado (404 - Not Found).
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFoundException(
            EntityNotFoundException ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    /**
     * Captura exceções de regras de negócios, argumentos ilegais e validações customizadas dos serviços.
     * Retorna HTTP 400 Bad Request com uma resposta estruturada de erro.
     */
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<ApiError> handleBusinessExceptions(
            RuntimeException ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Captura erros de estoque insuficiente durante o checkout (HTTP 409 Conflict).
     */
    @ExceptionHandler(EstoqueInsuficienteException.class)
    public ResponseEntity<ApiError> handleEstoqueInsuficiente(
            EstoqueInsuficienteException ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Captura erros de conflito de concorrência (HTTP 409 Conflict).
     */
    @ExceptionHandler(br.com.ecommerce.ecommerce.exception.ConflitoConcorrenciaException.class)
    public ResponseEntity<ApiError> handleConflitoConcorrencia(
            br.com.ecommerce.ecommerce.exception.ConflitoConcorrenciaException ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Captura exceções de Acesso Negado (HTTP 403 Forbidden).
     * Disparado quando um usuário autenticado tenta acessar um recurso para o qual não tem autorização.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.FORBIDDEN,
                "Você não tem permissão para acessar este recurso.",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Captura exceções de Credenciais Inválidas (HTTP 401 Unauthorized).
     * Disparado quando o e-mail ou a senha informados estão incorretos no login.
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(
            BadCredentialsException ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.UNAUTHORIZED,
                "E-mail ou senha incorretos.",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    /**
     * Captura qualquer outra exceção não tratada especificamente no servidor.
     * Retorna HTTP 500 Internal Server Error de forma limpa e segura.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGenericException(
            Exception ex, HttpServletRequest request) {
        
        ApiError response = new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro inesperado no servidor. Por favor, contate o administrador do sistema. Detalhes: " + ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
