package tn.esprit.educonnect.examservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.esprit.educonnect.examservice.dto.DossierAcademiqueDto;
import tn.esprit.educonnect.examservice.dto.EtudiantDto;
import tn.esprit.educonnect.examservice.dto.StudentInfo;
import tn.esprit.educonnect.examservice.exception.BadRequestException;
import tn.esprit.educonnect.examservice.exception.BusinessException;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.examservice.exception.StudentServiceUnavailableException;
import tn.esprit.educonnect.examservice.feign.StudentClient;

import java.util.List;
import java.util.Map;

/**
 * Accès au référentiel étudiant (MS2) avec traduction des erreurs techniques
 * en erreurs métier contrôlées.
 */
@Service
@RequiredArgsConstructor
public class StudentDirectoryService {

    private static final Logger log = LoggerFactory.getLogger(StudentDirectoryService.class);

    private final StudentClient studentClient;

    @Value("${educonnect.student-service.verify-class:true}")
    private boolean verifyClass;

    /**
     * Récupère un étudiant par son identifiant métier.
     */
    public EtudiantDto getEtudiant(Long etudiantId) {
        try {
            EtudiantDto etudiant = studentClient.getEtudiant(etudiantId);
            if (etudiant == null) {
                throw new StudentServiceUnavailableException(
                        "Le Student Service a renvoyé une réponse vide pour l'étudiant " + etudiantId);
            }
            return etudiant;
        } catch (FeignException ex) {
            if (ex.status() == 404) {
                throw new ResourceNotFoundException(
                        "ETUDIANT_INTROUVABLE",
                        "Aucun étudiant ne correspond à l'identifiant " + etudiantId + ".",
                        Map.of("etudiantId", etudiantId)
                );
            }
            throw traduire(ex);
        }
    }

    /**
     * Récupère le dossier académique (qui contient la classe) d'un étudiant.
     */
    public DossierAcademiqueDto getDossier(Long etudiantId) {
        try {
            DossierAcademiqueDto dossier = studentClient.getDossier(etudiantId);
            if (dossier == null) {
                throw new StudentServiceUnavailableException(
                        "Le Student Service a renvoyé un dossier vide pour l'étudiant " + etudiantId);
            }
            return dossier;
        } catch (FeignException ex) {
            if (ex.status() == 404) {
                throw new ResourceNotFoundException(
                        "DOSSIER_ACADEMIQUE_INTROUVABLE",
                        "Aucun dossier académique n'existe pour l'étudiant " + etudiantId + ".",
                        Map.of("etudiantId", etudiantId)
                );
            }
            throw traduire(ex);
        }
    }

    /**
     * Liste complète des étudiants (utilisée pour retrouver un profil à partir
     * du subject Keycloak, le MS2 n'exposant pas encore d'endpoint dédié).
     */
    public List<EtudiantDto> getAll() {
        try {
            List<EtudiantDto> etudiants = studentClient.getAllEtudiants();
            if (etudiants == null) throw new StudentServiceUnavailableException("Réponse vide du service Étudiants.");
            return etudiants;
        } catch (FeignException ex) {
            throw traduire(ex);
        }
    }

    private BusinessException traduire(FeignException ex) {
        log.warn("Échec de la requête Student, statut {}", ex.status());
        return switch (ex.status()) {
            case 401 -> new BusinessException(HttpStatus.UNAUTHORIZED, "NON_AUTHENTIFIE",
                    "Authentification requise par le service Étudiants.");
            case 403 -> new ForbiddenException("ACCES_REFUSE", "Accès au service Étudiants refusé.");
            default -> new StudentServiceUnavailableException(
                    "Le service Étudiants est momentanément indisponible. Veuillez réessayer.", ex);
        };
    }

    /**
     * Vérifie l'existence de l'étudiant et, si la configuration l'exige, que sa
     * classe correspond à celle de l'examen.
     */
    public StudentInfo verifierEtudiant(Long etudiantId, String classeAttendue) {
        EtudiantDto etudiant = getEtudiant(etudiantId);

        DossierAcademiqueDto dossier;
        try {
            dossier = getDossier(etudiantId);
        } catch (ResourceNotFoundException ex) {
            throw new BadRequestException(
                    "DOSSIER_ACADEMIQUE_INTROUVABLE",
                    "L'étudiant " + etudiantId + " ne possède pas de dossier académique : sa classe ne peut pas être vérifiée.",
                    Map.of("etudiantId", etudiantId)
            );
        }

        if (verifyClass
                && classeAttendue != null
                && !classeAttendue.isBlank()
                && (dossier.classe() == null || !dossier.classe().equalsIgnoreCase(classeAttendue))) {
            throw new BadRequestException(
                    "CLASSE_INCOMPATIBLE",
                    "L'étudiant " + etudiantId + " n'appartient pas à la classe de l'examen.",
                    Map.of(
                            "etudiantId", etudiantId,
                            "classeEtudiant", dossier.classe() == null ? "" : dossier.classe(),
                            "classeExamen", classeAttendue
                    )
            );
        }

        return new StudentInfo(
                etudiant.idEtudiant(),
                etudiant.keycloakId(),
                dossier.classe(),
                etudiant.nom(),
                etudiant.prenom()
        );
    }

    /**
     * Retrouve un étudiant à partir de son identifiant Keycloak.
     *
     * <p>Hypothèse documentée : le MS2 expose le champ {@code keycloakId} dans
     * le DTO Etudiant mais ne fournit pas encore d'endpoint de recherche par
     * keycloakId. On utilise donc GET /api/etudiants et on filtre côté client.
     * Si le MS2 ajoute un endpoint dédié, seule cette méthode sera à adapter.</p>
     */
    public StudentInfo trouverParKeycloakId(String keycloakId) {
        if (keycloakId == null || keycloakId.isBlank()) {
            throw new ForbiddenException(
                    "PROFIL_ETUDIANT_INTROUVABLE",
                    "Le jeton ne contient aucun identifiant Keycloak exploitable."
            );
        }

        EtudiantDto etudiant = getAll().stream()
                .filter(e -> e.keycloakId() != null && keycloakId.equals(e.keycloakId()))
                .findFirst()
                .orElseThrow(() -> new ForbiddenException(
                        "PROFIL_ETUDIANT_INTROUVABLE",
                        "Aucun profil étudiant n'est associé à l'utilisateur authentifié.",
                        Map.of("keycloakId", keycloakId)
                ));

        DossierAcademiqueDto dossier;
        try {
            dossier = getDossier(etudiant.idEtudiant());
        } catch (ResourceNotFoundException ex) {
            throw new ForbiddenException(
                    "PROFIL_ETUDIANT_INTROUVABLE",
                    "Le profil étudiant associé à l'utilisateur ne possède pas de dossier académique.",
                    Map.of("etudiantId", etudiant.idEtudiant())
            );
        }

        return new StudentInfo(
                etudiant.idEtudiant(),
                etudiant.keycloakId(),
                dossier.classe(),
                etudiant.nom(),
                etudiant.prenom()
        );
    }
}
