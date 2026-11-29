package tn.esprit.educonnect.examservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.examservice.dto.StatistiquesExamenResponse;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;
import tn.esprit.educonnect.examservice.repository.ResultatExamenRepository;

import java.util.Map;

/**
 * Calculs statistiques du domaine examens.
 *
 * <p>Règle du taux de réussite :
 * (notes publiées &gt;= 10 / résultats publiés) × 100.</p>
 */
@Service
@RequiredArgsConstructor
public class StatistiquesService {

    private static final double SEUIL_REUSSITE = 10.0;

    private final ExamenRepository examenRepository;
    private final ResultatExamenRepository resultatRepository;

    @Transactional(readOnly = true)
    public StatistiquesExamenResponse statistiquesExamen(Long idExamen) {
        Examen examen = examenRepository.findById(idExamen)
                .orElseThrow(() -> new tn.esprit.educonnect.examservice.exception.ResourceNotFoundException(
                        "EXAMEN_INTROUVABLE",
                        "Aucun examen ne correspond à l'identifiant " + idExamen + ".",
                        Map.of("idExamen", idExamen)
                ));

        long nombreResultats = resultatRepository.countByExamen_IdExamen(idExamen);
        long nombrePublies = resultatRepository.countByExamen_IdExamenAndStatutPublication(
                idExamen, StatutPublication.PUBLIE);
        long nombreReussis = resultatRepository
                .countByExamen_IdExamenAndStatutPublicationAndNoteGreaterThanEqual(
                        idExamen, StatutPublication.PUBLIE, SEUIL_REUSSITE);
        long nombreEchoues = nombrePublies - nombreReussis;

        Double moyenne = arrondir(resultatRepository.moyenneParExamen(idExamen));
        Double moyennePubliee = arrondir(
                resultatRepository.moyenneParExamenEtStatut(idExamen, StatutPublication.PUBLIE));
        Double tauxReussite = calculerTaux(nombreReussis, nombrePublies);

        return new StatistiquesExamenResponse(
                examen.getIdExamen(),
                examen.getMatiere(),
                examen.getClasse(),
                examen.getDateExamen(),
                examen.getTypeExamen(),
                nombreResultats,
                nombrePublies,
                moyenne,
                moyennePubliee,
                nombreReussis,
                nombreEchoues,
                tauxReussite,
                arrondir(resultatRepository.noteMinimaleParExamen(idExamen)),
                arrondir(resultatRepository.noteMaximaleParExamen(idExamen))
        );
    }

    /**
     * Taux de réussite = réussis / publiés × 100. Retourne 0 si aucun résultat
     * n'est publié.
     */
    private Double calculerTaux(long nombreReussis, long nombrePublies) {
        if (nombrePublies <= 0) {
            return 0.0;
        }
        return arrondir((nombreReussis * 100.0) / nombrePublies);
    }

    private Double arrondir(Double valeur) {
        if (valeur == null) {
            return null;
        }
        return Math.round(valeur * 100.0) / 100.0;
    }
}
