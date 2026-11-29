package tn.esprit.educonnect.examservice.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Conflit métier (HTTP 409) : salle déjà réservée, doublon de résultat...
 */
public class ConflictException extends BusinessException {

    public ConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }

    public ConflictException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.CONFLICT, code, message, details);
    }
}
