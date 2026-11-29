package tn.esprit.educonnect.examservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Représentation REST d'un examen.
 */
@Schema(name = "ExamenResponse", description = "Examen planifié")
public record ExamenResponse(
        Long idExamen,
        String matiere,
        LocalDate dateExamen,
        LocalTime heureDebut,
        Integer dureeMinutes,
        LocalTime heureFin,
        String salle,
        String classe,
        TypeExamen typeExamen
) {
}
