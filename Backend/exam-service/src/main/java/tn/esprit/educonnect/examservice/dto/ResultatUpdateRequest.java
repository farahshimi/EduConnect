package tn.esprit.educonnect.examservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Requête de modification d'une note existante.
 */
@Schema(name = "ResultatUpdateRequest", description = "Nouvelle valeur de la note")
public record ResultatUpdateRequest(

        @NotNull(message = "La note est obligatoire")
        @DecimalMin(value = "0.0", inclusive = true, message = "La note doit être comprise entre 0 et 20")
        @DecimalMax(value = "20.0", inclusive = true, message = "La note doit être comprise entre 0 et 20")
        @Schema(example = "16.0", minimum = "0", maximum = "20")
        Double note
) {
}
