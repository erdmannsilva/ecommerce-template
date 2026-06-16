package br.com.ecommerce.ecommerce.exception;

/**
 * Exceção de negócio lançada quando ocorre um conflito de concorrência otimista
 * (ex: o produto foi editado por outro usuário simultaneamente).
 */
public class ConflitoConcorrenciaException extends RuntimeException {
    public ConflitoConcorrenciaException(String message) {
        super(message);
    }
}
