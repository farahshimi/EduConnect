package tn.esprit.educonnect.studentservice.dto;

import java.util.List;

public record EtudiantExamensResponse(
        Long etudiantId,
        String classe,
        List<ExamenSummary> examens
) {
}
