package tn.esprit.educonnect.examservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Requête de création ou de modification d'un examen.
 */
@Schema(name = "ExamenRequest", description = "Données de planification d'un examen")
public record ExamenRequest(

        @NotBlank(message = "La matière est obligatoire")
        @Size(max = 120, message = "La matière ne doit pas dépasser 120 caractères")
        @Schema(example = "Architecture des microservices")
        String matiere,

        @NotNull(message = "La date de l'examen est obligatoire")
        @Schema(example = "2026-12-15")
        LocalDate dateExamen,

        @NotNull(message = "L'heure de début est obligatoire")
        @Schema(example = "09:00")
        LocalTime heureDebut,

        @NotNull(message = "La durée est obligatoire")
        @Min(value = 1, message = "La durée doit être supérieure à 0 minute")
        @Max(value = 720, message = "La durée ne doit pas dépasser 720 minutes")
        @Schema(example = "120")
        Integer dureeMinutes,

        @NotBlank(message = "La salle est obligatoire")
        @Size(max = 60, message = "La salle ne doit pas dépasser 60 caractères")
        @Schema(example = "Amphi A")
        String salle,

        @NotBlank(message = "La classe est obligatoire")
        @Size(max = 60, message = "La classe ne doit pas dépasser 60 caractères")
        @Schema(example = "GL3-A")
        String classe,

        @NotNull(message = "Le type d'examen est obligatoire")
        @Schema(example = "PARTIEL")
        TypeExamen typeExamen
) {
}
