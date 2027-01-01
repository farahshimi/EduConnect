package tn.esprit.educonnect.studentservice.event;

import java.time.LocalDateTime;

public record AdhesionAccepteeMessage(
        Long adhesionId,
        Long clubId,
        Long etudiantId,
        LocalDateTime dateAcceptation
) {
}
