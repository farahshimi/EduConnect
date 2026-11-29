package tn.esprit.educonnect.examservice.event;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Événement métier publié vers Smart Analytics (MS5) lorsqu'un résultat est
 * publié.
 *
 * <p>{@code eventId} est stable et sert de clé d'idempotence au consommateur :
 * un même événement peut être réémis sans être traité deux fois.</p>
 */
public record ResultatPublieEvent(
        String eventId,
        Long idResultat,
        Long idExamen,
        Long etudiantId,
        String matiere,
        String classe,
        Double note,
        LocalDate datePublication,
        LocalDateTime occurredAt
) {
}
