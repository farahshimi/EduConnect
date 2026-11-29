package tn.esprit.educonnect.examservice.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.examservice.client.StudentDirectoryService;
import tn.esprit.educonnect.examservice.dto.ResultatRequest;
import tn.esprit.educonnect.examservice.dto.ResultatResponse;
import tn.esprit.educonnect.examservice.dto.ResultatUpdateRequest;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.entity.ResultatExamen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.event.ResultatEventPublisher;
import tn.esprit.educonnect.examservice.event.ResultatPublieEvent;
import tn.esprit.educonnect.examservice.exception.BadRequestException;
import tn.esprit.educonnect.examservice.exception.ConflictException;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.examservice.mapper.ResultatMapper;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;
import tn.esprit.educonnect.examservice.repository.ResultatExamenRepository;
import tn.esprit.educonnect.examservice.security.CurrentUserService;
import tn.esprit.educonnect.examservice.security.StudentIdentityService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Logique métier des résultats : saisie, modification, publication,
 * consultation sécurisée et émission de l'événement ResultatPublie.
 */
@Service
@RequiredArgsConstructor
public class ResultatService {

    private static final Logger log = LoggerFactory.getLogger(ResultatService.class);

    private final ResultatExamenRepository resultatRepository;
    private final ExamenRepository examenRepository;
    private final ResultatMapper resultatMapper;
    private final StudentDirectoryService studentDirectoryService;
    private final StudentIdentityService studentIdentityService;
    private final CurrentUserService currentUserService;
    private final ResultatEventPublisher resultatEventPublisher;

    @Transactional
    public ResultatResponse saisir(ResultatRequest request) {
        validerRequete(request);
        Examen examen = obtenirExamen(request.examenId());

        if (resultatRepository.existsByExamen_IdExamenAndEtudiantId(request.examenId(), request.etudiantId())) {
            throw new ConflictException(
                    "RESULTAT_DUPLIQUE",
                    "Un résultat existe déjà pour cet étudiant et cet examen.",
                    Map.of(
                            "examenId", request.examenId(),
                            "etudiantId", request.etudiantId()
                    )
            );
        }

        // Vérification synchrone de l'identité et de la classe auprès du MS2.
        studentDirectoryService.verifierEtudiant(request.etudiantId(), examen.getClasse());

        ResultatExamen resultat = ResultatExamen.builder()
                .examen(examen)
                .etudiantId(request.etudiantId())
                .note(request.note())
                .statutPublication(StatutPublication.NON_PUBLIE)
                .build();

        return resultatMapper.toResponse(resultatRepository.save(resultat));
    }

    @Transactional
    public ResultatResponse modifier(Long id, ResultatUpdateRequest request) {
        if (request == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "La requête est obligatoire.");
        }
        validerNote(request.note());

        ResultatExamen resultat = obtenirResultat(id);
        if (resultat.getStatutPublication() == StatutPublication.PUBLIE) {
            throw new ConflictException(
                    "RESULTAT_DEJA_PUBLIE",
                    "Une note publiée ne peut plus être modifiée. Contactez l'administration pour une correction exceptionnelle.",
                    Map.of("idResultat", id)
            );
        }

        resultat.setNote(request.note());
        return resultatMapper.toResponse(resultatRepository.save(resultat));
    }

    @Transactional
    public ResultatResponse publier(Long id) {
        ResultatExamen resultat = obtenirResultat(id);

        if (resultat.getStatutPublication() == StatutPublication.PUBLIE) {
            // Publication idempotente : aucun second événement n'est émis.
            return resultatMapper.toResponse(resultat);
        }

        resultat.setStatutPublication(StatutPublication.PUBLIE);
        resultat.setDatePublication(LocalDate.now());
        ResultatExamen publie = resultatRepository.save(resultat);

        publierEvenementSansBloquer(publie);
        return resultatMapper.toResponse(publie);
    }

    /**
     * Résultats d'un étudiant. Un étudiant ne voit que ses propres résultats
     * publiés ; le personnel autorisé voit tout.
     */
    @Transactional(readOnly = true)
    public List<ResultatResponse> listerParEtudiant(Long etudiantId) {
        studentIdentityService.verifierAccesEtudiant(etudiantId);

        List<ResultatExamen> resultats;
        if (estEtudiantPur()) {
            resultats = resultatRepository
                    .findByEtudiantIdAndStatutPublicationOrderByExamen_DateExamenDescExamen_HeureDebutDesc(
                            etudiantId, StatutPublication.PUBLIE);
        } else {
            resultats = resultatRepository
                    .findByEtudiantIdOrderByExamen_DateExamenDescExamen_HeureDebutDesc(etudiantId);
        }
        return resultatMapper.toResponseList(resultats);
    }

    @Transactional(readOnly = true)
    public ResultatResponse consulter(Long id) {
        ResultatExamen resultat = obtenirResultat(id);

        if (estEtudiantPur()) {
            studentIdentityService.verifierAccesEtudiant(resultat.getEtudiantId());
            if (resultat.getStatutPublication() != StatutPublication.PUBLIE) {
                throw new ForbiddenException(
                        "RESULTAT_NON_PUBLIE",
                        "Ce résultat n'est pas encore publié.",
                        Map.of("idResultat", id)
                );
            }
        }

        return resultatMapper.toResponse(resultat);
    }

    @Transactional(readOnly = true)
    public ResultatExamen obtenirResultat(Long id) {
        return resultatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "RESULTAT_INTROUVABLE",
                        "Aucun résultat ne correspond à l'identifiant " + id + ".",
                        Map.of("idResultat", id)
                ));
    }

    private Examen obtenirExamen(Long idExamen) {
        return examenRepository.findById(idExamen)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EXAMEN_INTROUVABLE",
                        "Aucun examen ne correspond à l'identifiant " + idExamen + ".",
                        Map.of("idExamen", idExamen)
                ));
    }

    private void validerRequete(ResultatRequest request) {
        if (request == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "La requête est obligatoire.");
        }
        if (request.examenId() == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "L'identifiant de l'examen est obligatoire.");
        }
        if (request.etudiantId() == null) {
            throw new BadRequestException("DONNEES_INVALIDES", "L'identifiant de l'étudiant est obligatoire.");
        }
        validerNote(request.note());
    }

    private void validerNote(Double note) {
        if (note == null) {
            throw new BadRequestException("NOTE_INVALIDE", "La note est obligatoire.");
        }
        if (note.isNaN() || note.isInfinite()) {
            throw new BadRequestException("NOTE_INVALIDE", "La note doit être un nombre réel.");
        }
        if (note < 0.0 || note > 20.0) {
            throw new BadRequestException(
                    "NOTE_INVALIDE",
                    "La note doit être comprise entre 0 et 20.",
                    Map.of("note", note, "minimum", 0, "maximum", 20)
            );
        }
    }

    private void publierEvenementSansBloquer(ResultatExamen resultat) {
        ResultatPublieEvent evenement = new ResultatPublieEvent(
                UUID.randomUUID().toString(),
                resultat.getIdResultat(),
                resultat.getExamen().getIdExamen(),
                resultat.getEtudiantId(),
                resultat.getExamen().getMatiere(),
                resultat.getExamen().getClasse(),
                resultat.getNote(),
                resultat.getDatePublication(),
                LocalDateTime.now()
        );

        try {
            resultatEventPublisher.publier(evenement);
        } catch (Exception ex) {
            // La publication du résultat ne doit jamais échouer à cause d'Analytics.
            log.error("Échec de la publication de l'événement ResultatPublie pour le résultat {} : {}",
                    resultat.getIdResultat(), ex.getMessage(), ex);
        }
    }

    private boolean estEtudiantPur() {
        return currentUserService.isEtudiant() && !currentUserService.isStaff();
    }
}
