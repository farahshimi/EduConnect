package tn.esprit.educonnect.examservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Le Student Service est injoignable ou répond en erreur (HTTP 503).
 */
public class StudentServiceUnavailableException extends BusinessException {

    public StudentServiceUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_ETUDIANT_INDISPONIBLE", message);
    }

    public StudentServiceUnavailableException(String message, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_ETUDIANT_INDISPONIBLE", message);
        initCause(cause);
    }
}
