package br.com.ecommerce.ecommerce.api.exception;

import org.springframework.http.HttpStatus;
import java.util.List;

public class ApiValidationError extends ApiError {
    private List<FieldError> errors;

    public ApiValidationError() {
        super();
    }

    public ApiValidationError(HttpStatus status, String message, String path, List<FieldError> errors) {
        super(status, message, path);
        this.errors = errors;
    }

    public List<FieldError> getErrors() {
        return errors;
    }

    public void setErrors(List<FieldError> errors) {
        this.errors = errors;
    }

    public static class FieldError {
        private String field;
        private String message;

        public FieldError() {}

        public FieldError(String field, String message) {
            this.field = field;
            this.message = message;
        }

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
