package tn.esprit.educonnect.examservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;

import java.time.LocalDate;

/**
 * Représentation REST d'un résultat d'examen.
 */
@Schema(name = "ResultatResponse", description = "Résultat d'un étudiant à un examen")
public record ResultatResponse(
        Long idResultat,
        Long examenId,
        String matiere,
        String classe,
        LocalDate dateExamen,
        Long etudiantId,
        Double note,
        StatutPublication statutPublication,
        LocalDate datePublication
) {
}
