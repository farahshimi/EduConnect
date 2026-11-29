package tn.esprit.educonnect.examservice.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Requête métier invalide (HTTP 400).
 */
public class BadRequestException extends BusinessException {

    public BadRequestException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }

    public BadRequestException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.BAD_REQUEST, code, message, details);
    }
}
