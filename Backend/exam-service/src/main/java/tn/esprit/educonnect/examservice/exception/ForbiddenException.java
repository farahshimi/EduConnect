package tn.esprit.educonnect.examservice.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Accès explicitement refusé par une règle métier (HTTP 403).
 */
public class ForbiddenException extends BusinessException {

    public ForbiddenException(String code, String message) {
        super(HttpStatus.FORBIDDEN, code, message);
    }

    public ForbiddenException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.FORBIDDEN, code, message, details);
    }
}
