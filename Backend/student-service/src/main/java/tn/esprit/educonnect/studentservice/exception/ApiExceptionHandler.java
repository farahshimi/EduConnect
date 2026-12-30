package tn.esprit.educonnect.studentservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(EtudiantConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(
            EtudiantConflictException exception,
            HttpServletRequest request
    ) {
        return response(HttpStatus.CONFLICT, exception.getCode(), exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(EtudiantNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            EtudiantNotFoundException exception,
            HttpServletRequest request
    ) {
        return response(HttpStatus.NOT_FOUND, "ETUDIANT_INTROUVABLE", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DossierAcademiqueNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleDossierNotFound(
            DossierAcademiqueNotFoundException exception,
            HttpServletRequest request
    ) {
        return response(HttpStatus.NOT_FOUND, "DOSSIER_ACADEMIQUE_INTROUVABLE", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ExamServiceUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleExamServiceUnavailable(
            ExamServiceUnavailableException exception,
            HttpServletRequest request
    ) {
        log.error("Synchronous call to Exam Service failed on {}: {}", request.getRequestURI(), exception.getMessage());
        return response(HttpStatus.SERVICE_UNAVAILABLE, "EXAM_SERVICE_INDISPONIBLE", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        log.warn("Student data constraint violation on {}: {}", request.getRequestURI(), exception.getMostSpecificCause().getMessage());
        return response(
                HttpStatus.CONFLICT,
                "DONNEES_EN_CONFLIT",
                "Un étudiant existe déjà avec ces informations uniques.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage())
        );
        return response(
                HttpStatus.BAD_REQUEST,
                "DONNEES_INVALIDES",
                "Vérifiez les champs signalés.",
                request,
                fieldErrors
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return response(
                HttpStatus.BAD_REQUEST,
                "CORPS_REQUETE_INVALIDE",
                "Le corps de la requête est invalide ou contient une valeur au mauvais format.",
                request,
                Map.of()
        );
    }

    private ResponseEntity<ApiErrorResponse> response(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            Map<String, String> details
    ) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                Instant.now(),
                status.value(),
                code,
                message,
                request.getRequestURI(),
                details
        ));
    }
}
