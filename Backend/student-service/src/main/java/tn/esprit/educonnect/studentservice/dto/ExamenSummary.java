package tn.esprit.educonnect.studentservice.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record ExamenSummary(
        Long idExamen,
        String matiere,
        LocalDate dateExamen,
        LocalTime heureDebut,
        Integer dureeMinutes,
        LocalTime heureFin,
        String salle,
        String classe,
        String typeExamen
) {
}
