package tn.esprit.educonnect.examservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tn.esprit.educonnect.examservice.dto.ApiErrorResponse;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestion centralisée des erreurs de l'API.
 * Toutes les réponses d'erreur respectent le même format JSON.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity
                .status(ex.getStatus())
                .body(construire(ex.getStatus(), ex.getCode(), ex.getMessage(), request, ex.getDetails()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, Object> champs = new LinkedHashMap<>();
        for (FieldError erreur : ex.getBindingResult().getFieldErrors()) {
            champs.put(erreur.getField(), erreur.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(construire(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ECHOUEE",
                "Les données fournies sont invalides.",
                request,
                Map.of("champs", champs)
        ));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(
            HandlerMethodValidationException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.badRequest().body(construire(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ECHOUEE",
                "Les paramètres de la requête sont invalides.",
                request,
                null
        ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        Map<String, Object> champs = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v ->
                champs.put(v.getPropertyPath().toString(), v.getMessage()));
        return ResponseEntity.badRequest().body(construire(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ECHOUEE",
                "Les données fournies sont invalides.",
                request,
                Map.of("champs", champs)
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.badRequest().body(construire(
                HttpStatus.BAD_REQUEST,
                "CORPS_REQUETE_INVALIDE",
                "Le corps JSON est invalide ou contient une valeur non reconnue.",
                request,
                null
        ));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.badRequest().body(construire(
                HttpStatus.BAD_REQUEST,
                "PARAMETRE_INVALIDE",
                "Le paramètre '%s' possède une valeur invalide.".formatted(ex.getName()),
                request,
                null
        ));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.badRequest().body(construire(
                HttpStatus.BAD_REQUEST,
                "PARAMETRE_MANQUANT",
                "Le paramètre '%s' est obligatoire.".formatted(ex.getParameterName()),
                request,
                null
        ));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoResource(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(construire(
                HttpStatus.NOT_FOUND,
                "RESSOURCE_INTROUVABLE",
                "La ressource demandée n'existe pas.",
                request,
                null
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(construire(
                HttpStatus.FORBIDDEN,
                "ACCES_REFUSE",
                "Vous n'êtes pas autorisé à effectuer cette opération.",
                request,
                null
        ));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(construire(
                HttpStatus.UNAUTHORIZED,
                "NON_AUTHENTIFIE",
                "Une authentification valide est requise.",
                request,
                null
        ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        log.warn("Violation de contrainte d'intégrité : {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(construire(
                HttpStatus.CONFLICT,
                "DONNEE_EN_CONFLIT",
                "L'opération viole une contrainte d'intégrité des données.",
                request,
                null
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Erreur interne non gérée sur {} {}", request.getMethod(), request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(construire(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERREUR_INTERNE",
                "Une erreur interne est survenue. Veuillez réessayer plus tard.",
                request,
                null
        ));
    }

    private ApiErrorResponse construire(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            Map<String, Object> details
    ) {
        return new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                code,
                message,
                request.getRequestURI(),
                details
        );
    }
}
