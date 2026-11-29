package tn.esprit.educonnect.examservice.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Ressource inexistante (HTTP 404).
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }

    public ResourceNotFoundException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.NOT_FOUND, code, message, details);
    }
}
