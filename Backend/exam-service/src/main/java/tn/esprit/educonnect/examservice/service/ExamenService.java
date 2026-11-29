package tn.esprit.educonnect.examservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tn.esprit.educonnect.examservice.dto.ExamenRequest;
import tn.esprit.educonnect.examservice.dto.ExamenResponse;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.exception.BadRequestException;
import tn.esprit.educonnect.examservice.exception.ConflictException;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.examservice.mapper.ExamenMapper;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;
import tn.esprit.educonnect.examservice.repository.ExamenSpecifications;
import tn.esprit.educonnect.examservice.repository.ResultatExamenRepository;
import tn.esprit.educonnect.examservice.security.CurrentUserService;
import tn.esprit.educonnect.examservice.security.StudentIdentityService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Logique métier de la gestion des examens : planification, modification,
 * suppression, recherche, contrôle d'accès et détection des conflits de salle.
 */
@Service
@RequiredArgsConstructor
public class ExamenService {

    private final ExamenRepository examenRepository;
    private final ResultatExamenRepository resultatExamenRepository;
    private final ExamenMapper examenMapper;
    private final CurrentUserService currentUserService;
    private final StudentIdentityService studentIdentityService;

    @Transactional
    public ExamenResponse creer(ExamenRequest request) {
        validerRequete(request);
        verifierConflitSalle(request, null);

        Examen examen = examenMapper.toEntity(request);
        Examen enregistre = examenRepository.save(examen);
        return examenMapper.toResponse(enregistre);
    }

    @Transactional
    public ExamenResponse modifier(Long id, ExamenRequest request) {
        validerRequete(request);
        Examen examen = obtenirExamen(id);
        verifierConflitSalle(request, id);

        examenMapper.updateEntity(examen, request);
        return examenMapper.toResponse(examenRepository.save(examen));
    }

    @Transactional
    public void supprimer(Long id) {
        Examen examen = obtenirExamen(id);
        // Les résultats appartiennent au même domaine métier : suppression en cascade locale.
        resultatExamenRepository.deleteByExamen_IdExamen(id);
        examenRepository.delete(examen);
    }

    @Transactional(readOnly = true)
    public List<ExamenResponse> lister(
            String matiere,
            String classe,
            LocalDate dateExamen,
            TypeExamen typeExamen,
            String recherche
    ) {
        String classeEffective = classe;
        if (estEtudiantPur()) {
            // Un étudiant ne voit que les examens de sa propre classe.
            classeEffective = studentIdentityService.getCurrentClasse();
        }

        Specification<Examen> specification = ExamenSpecifications.filtrer(
                matiere, classeEffective, dateExamen, typeExamen, recherche
        );
        Sort tri = Sort.by(
                Sort.Order.asc("dateExamen"),
                Sort.Order.asc("heureDebut")
        );
        return examenMapper.toResponseList(examenRepository.findAll(specification, tri));
    }

    @Transactional(readOnly = true)
    public ExamenResponse consulter(Long id) {
        Examen examen = obtenirExamen(id);
        verifierAccesExamen(examen);
        return examenMapper.toResponse(examen);
    }

    /**
     * Retourne l'entité ou lève une 404. Utilisé par les services du même
     * domaine (résultats, statistiques).
     */
    @Transactional(readOnly = true)
    public Examen obtenirExamen(Long id) {
        return examenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EXAMEN_INTROUVABLE",
                        "Aucun examen ne correspond à l'identifiant " + id + ".",
                        Map.of("idExamen", id)
                ));
    }

    /**
     * Vérifie qu'un étudiant ne consulte que les examens de sa classe.
     */
    public void verifierAccesExamen(Examen examen) {
        if (!estEtudiantPur()) {
            return;
        }
        String classeEtudiant = studentIdentityService.getCurrentClasse();
        if (examen.getClasse() == null || !examen.getClasse().equalsIgnoreCase(classeEtudiant)) {
            throw new ForbiddenException(
                    "ACCES_EXAMEN_REFUSE",
                    "Un étudiant ne peut consulter que les examens de sa classe.",
                    Map.of("idExamen", examen.getIdExamen())
            );
        }
    }

    /**
     * Détecte un conflit de réservation de salle.
     *
     * <p>Deux examens de la même salle, à la même date, sont en conflit si
     * leurs intervalles [début, fin[ se chevauchent. La durée est prise en
     * compte et l'examen en cours de modification est exclu.</p>
     */
    private void verifierConflitSalle(ExamenRequest request, Long idExamenExclu) {
        LocalDateTime debut = LocalDateTime.of(request.dateExamen(), request.heureDebut());
        LocalDateTime fin = debut.plusMinutes(request.dureeMinutes());

        if (!fin.toLocalDate().equals(request.dateExamen())) {
            throw new BadRequestException(
                    "HORAIRE_INVALIDE",
                    "Un examen ne peut pas se terminer après minuit. Réduisez la durée ou avancez l'heure de début."
            );
        }

        List<Examen> examensExistants = idExamenExclu == null
                ? examenRepository.findBySalleIgnoreCaseAndDateExamen(request.salle().trim(), request.dateExamen())
                : examenRepository.findBySalleIgnoreCaseAndDateExamenAndIdExamenNot(
                        request.salle().trim(), request.dateExamen(), idExamenExclu);

        for (Examen existant : examensExistants) {
            LocalDateTime debutExistant = LocalDateTime.of(existant.getDateExamen(), existant.getHeureDebut());
            LocalDateTime finExistante = debutExistant.plusMinutes(existant.getDureeMinutes());

            boolean chevauchement = debut.isBefore(finExistante) && debutExistant.isBefore(fin);
            if (chevauchement) {
                Map<String, Object> details = new LinkedHashMap<>();
                details.put("idExamenEnConflit", existant.getIdExamen());
                details.put("salle", existant.getSalle());
                details.put("dateExamen", existant.getDateExamen());
                details.put("heureDebut", existant.getHeureDebut());
                details.put("heureFin", finExistante.toLocalTime());
                details.put("matiere", existant.getMatiere());
                throw new ConflictException(
                        "CONFLIT_SALLE",
                        "La salle %s est déjà réservée le %s de %s à %s."
                                .formatted(existant.getSalle(), existant.getDateExamen(),
                                        existant.getHeureDebut(), finExistante.toLocalTime()),
                        details
                );
            }
        }
    }

    private void validerRequete(ExamenRequest request) {
        if (request == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "La requête est obligatoire.");
        }
        if (!StringUtils.hasText(request.matiere())) {
            throw new BadRequestException("DONNEES_INVALIDES", "La matière est obligatoire.");
        }
        if (request.dateExamen() == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "La date de l'examen est obligatoire.");
        }
        if (request.heureDebut() == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "L'heure de début est obligatoire.");
        }
        if (request.dureeMinutes() == null || request.dureeMinutes() <= 0) {
            throw new BadRequestException("DUREE_INVALIDE", "La durée doit être supérieure à 0 minute.");
        }
        if (request.dureeMinutes() > 720) {
            throw new BadRequestException("DUREE_INVALIDE", "La durée ne doit pas dépasser 720 minutes.");
        }
        if (!StringUtils.hasText(request.salle())) {
            throw new BadRequestException("DONNEES_INVALIDES", "La salle est obligatoire.");
        }
        if (!StringUtils.hasText(request.classe())) {
            throw new BadRequestException("DONNEES_INVALIDES", "La classe est obligatoire.");
        }
        if (request.typeExamen() == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "Le type d'examen est obligatoire.");
        }
    }

    private boolean estEtudiantPur() {
        return currentUserService.isEtudiant() && !currentUserService.isStaff();
    }
}
