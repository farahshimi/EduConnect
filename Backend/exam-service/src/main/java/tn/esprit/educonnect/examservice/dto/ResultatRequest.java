package tn.esprit.educonnect.examservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Requête de saisie d'une note.
 */
@Schema(name = "ResultatRequest", description = "Saisie d'une note pour un étudiant et un examen")
public record ResultatRequest(

        @NotNull(message = "L'identifiant de l'examen est obligatoire")
        Long examenId,

        @NotNull(message = "L'identifiant de l'étudiant est obligatoire")
        Long etudiantId,

        @NotNull(message = "La note est obligatoire")
        @DecimalMin(value = "0.0", inclusive = true, message = "La note doit être comprise entre 0 et 20")
        @DecimalMax(value = "20.0", inclusive = true, message = "La note doit être comprise entre 0 et 20")
        @Schema(example = "14.5", minimum = "0", maximum = "20")
        Double note
) {
}
