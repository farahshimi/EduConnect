package tn.esprit.educonnect.examservice.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.educonnect.examservice.dto.ExamenRequest;
import tn.esprit.educonnect.examservice.dto.ExamenResponse;
import tn.esprit.educonnect.examservice.entity.Examen;

import java.util.List;

/**
 * Conversion Entity &lt;-&gt; DTO pour les examens.
 * Les entités JPA ne sont jamais exposées directement par l'API.
 */
@Component
public class ExamenMapper {

    public Examen toEntity(ExamenRequest request) {
        Examen examen = new Examen();
        appliquer(examen, request);
        return examen;
    }

    public void updateEntity(Examen examen, ExamenRequest request) {
        appliquer(examen, request);
    }

    private void appliquer(Examen examen, ExamenRequest request) {
        examen.setMatiere(nettoyer(request.matiere()));
        examen.setDateExamen(request.dateExamen());
        examen.setHeureDebut(request.heureDebut());
        examen.setDureeMinutes(request.dureeMinutes());
        examen.setSalle(nettoyer(request.salle()));
        examen.setClasse(nettoyer(request.classe()));
        examen.setTypeExamen(request.typeExamen());
    }

    public ExamenResponse toResponse(Examen examen) {
        return new ExamenResponse(
                examen.getIdExamen(),
                examen.getMatiere(),
                examen.getDateExamen(),
                examen.getHeureDebut(),
                examen.getDureeMinutes(),
                examen.getHeureDebut().plusMinutes(examen.getDureeMinutes()),
                examen.getSalle(),
                examen.getClasse(),
                examen.getTypeExamen()
        );
    }

    public List<ExamenResponse> toResponseList(List<Examen> examens) {
        return examens.stream().map(this::toResponse).toList();
    }

    private String nettoyer(String valeur) {
        return valeur == null ? null : valeur.trim();
    }
}
