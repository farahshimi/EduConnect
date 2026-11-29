package tn.esprit.educonnect.examservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalDate;

/**
 * Statistiques calculées pour un examen.
 *
 * <p>{@code moyenne} porte sur l'ensemble des notes saisies (formule du PDF :
 * somme des notes / nombre de résultats). {@code moyennePubliee},
 * {@code nombreReussis} et {@code tauxReussite} portent uniquement sur les
 * résultats publiés, conformément à la règle du cahier des charges.</p>
 */
@Schema(name = "StatistiquesExamenResponse", description = "Statistiques d'un examen")
public record StatistiquesExamenResponse(
        Long examenId,
        String matiere,
        String classe,
        LocalDate dateExamen,
        TypeExamen typeExamen,
        long nombreResultats,
        long nombreResultatsPublies,
        Double moyenne,
        Double moyennePubliee,
        long nombreReussis,
        long nombreEchoues,
        Double tauxReussite,
        Double noteMin,
        Double noteMax
) {
}
