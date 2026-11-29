package tn.esprit.educonnect.examservice.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import tn.esprit.educonnect.examservice.client.StudentDirectoryService;
import tn.esprit.educonnect.examservice.client.StudentInfo;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Résolution de l'identité métier de l'étudiant à partir du JWT.
 *
 * <p>Ordre de résolution :</p>
 * <ol>
 *   <li>claim signé {@code etudiantId} (ou {@code studentId}) ;</li>
 *   <li>claim signé {@code classe} pour éviter un appel réseau ;</li>
 *   <li>à défaut, recherche du profil par {@code keycloakId} auprès du MS2.</li>
 * </ol>
 *
 * <p>Un étudiant ne peut jamais consulter les résultats d'un autre étudiant :
 * l'identifiant de l'URL est systématiquement comparé à l'identité du JWT.</p>
 */
@Service
@RequiredArgsConstructor
public class StudentIdentityService {

    private static final Duration DUREE_CACHE = Duration.ofMinutes(5);

    private final CurrentUserService currentUserService;
    private final StudentDirectoryService studentDirectoryService;

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    /**
     * Identité complète de l'étudiant connecté (classe incluse si disponible).
     */
    public StudentInfo getCurrentStudent() {
        return resoudre(true);
    }

    /**
     * Identifiant métier de l'étudiant connecté.
     */
    public Long getCurrentEtudiantId() {
        return resoudre(false).idEtudiant();
    }

    /**
     * Classe de l'étudiant connecté. Une classe absente du JWT est récupérée
     * depuis le dossier académique du MS2.
     */
    public String getCurrentClasse() {
        StudentInfo info = resoudre(true);
        if (info.classe() == null || info.classe().isBlank()) {
            throw new ForbiddenException(
                    "CLASSE_ETUDIANT_INTROUVABLE",
                    "La classe de l'étudiant connecté est introuvable. Contactez l'administration.",
                    Map.of("etudiantId", info.idEtudiant())
            );
        }
        return info.classe();
    }

    /**
     * Vérifie que l'utilisateur courant peut consulter les données de
     * l'étudiant ciblé. Le personnel autorisé peut tout consulter ; un étudiant
     * ne peut consulter que ses propres données.
     */
    public void verifierAccesEtudiant(Long etudiantId) {
        if (currentUserService.isStaff()) {
            return;
        }
        if (!currentUserService.isEtudiant()) {
            throw new ForbiddenException(
                    "ACCES_REFUSE",
                    "Vous n'êtes pas autorisé à consulter les résultats de cet étudiant."
            );
        }
        Long identiteCourante = getCurrentEtudiantId();
        if (!Objects.equals(identiteCourante, etudiantId)) {
            throw new ForbiddenException(
                    "ACCES_RESULTATS_ETRANGER",
                    "Un étudiant ne peut consulter que ses propres résultats.",
                    Map.of("etudiantIdDemande", etudiantId)
            );
        }
    }

    private StudentInfo resoudre(boolean classeRequise) {
        Jwt jwt = currentUserService.getJwt();
        if (jwt == null) {
            throw new ForbiddenException(
                    "ETUDIANT_NON_AUTHENTIFIE",
                    "Aucune identité étudiante n'est disponible dans le jeton d'authentification."
            );
        }

        Long etudiantId = currentUserService.getClaimAsLong("etudiantId");
        if (etudiantId == null) {
            etudiantId = currentUserService.getClaimAsLong("studentId");
        }
        String classeClaim = currentUserService.getClaimAsString("classe");
        String subject = jwt.getSubject();

        String cleCache = subject + "|" + etudiantId + "|" + classeClaim + "|" + classeRequise;
        CacheEntry entry = cache.get(cleCache);
        if (entry != null && entry.expiresAt().isAfter(Instant.now())) {
            return entry.info();
        }

        StudentInfo info;
        if (etudiantId != null) {
            String classe = classeClaim;
            if ((classe == null || classe.isBlank()) && classeRequise) {
                try {
                    classe = studentDirectoryService.getDossier(etudiantId).classe();
                } catch (ResourceNotFoundException ex) {
                    classe = null;
                }
            }
            info = new StudentInfo(etudiantId, subject, classe, null, null);
        } else {
            info = studentDirectoryService.trouverParKeycloakId(subject);
            if (classeClaim != null && !classeClaim.isBlank()) {
                info = new StudentInfo(info.idEtudiant(), info.keycloakId(), classeClaim, info.nom(), info.prenom());
            }
        }

        cache.put(cleCache, new CacheEntry(info, Instant.now().plus(DUREE_CACHE)));
        return info;
    }

    private record CacheEntry(StudentInfo info, Instant expiresAt) {
    }
}
