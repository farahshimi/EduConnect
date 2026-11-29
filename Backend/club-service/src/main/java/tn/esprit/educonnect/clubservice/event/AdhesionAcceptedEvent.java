package tn.esprit.educonnect.clubservice.event;

import java.time.LocalDateTime;

public record AdhesionAcceptedEvent(
    Long adhesionId,
    Long clubId,
    Long etudiantId,
    LocalDateTime dateAcceptation
) {
}
