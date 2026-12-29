package tn.esprit.internshipservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.internshipservice.entity.CandidatureStage;
import tn.esprit.internshipservice.enums.StatutCandidature;
import tn.esprit.internshipservice.service.CandidatureStageService;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureStageController {

    private final CandidatureStageService service;

    private boolean isManager(JwtAuthenticationToken jwt) {

        return jwt.getAuthorities().stream()
                .anyMatch(a -> List.of(
                        "ROLE_ADMIN",
                        "ROLE_RESPONSABLE_UNIVERSITAIRE"
                ).contains(a.getAuthority()));
    }

    private Long currentStudentId(JwtAuthenticationToken jwt) {

        Object id = jwt.getToken().getClaim("etudiantId");

        if (id == null) {
            id = jwt.getToken().getClaim("studentId");
        }

        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Identifiant etudiant absent du JWT"
            );
        }

        try {
            return Long.valueOf(id.toString());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Identifiant etudiant invalide"
            );
        }
    }

    private CandidatureStage verifierAcces(
            Long id,
            JwtAuthenticationToken jwt) {

        CandidatureStage candidature =
                service.consulterCandidature(id);

        if (!isManager(jwt) &&
                !Objects.equals(
                        candidature.getEtudiantId(),
                        currentStudentId(jwt))) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces interdit a cette candidature"
            );
        }

        return candidature;
    }

    @PostMapping("/offre/{offreId}")
    public CandidatureStage postuler(
            @PathVariable Long offreId,
            @RequestBody CandidatureStage candidature,
            JwtAuthenticationToken jwt) {

        Long studentId = currentStudentId(jwt);

        if (candidature.getEtudiantId() != null &&
                !Objects.equals(
                        candidature.getEtudiantId(),
                        studentId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez postuler que pour vous-meme"
            );
        }

        candidature.setEtudiantId(studentId);

        return service.postuler(offreId, candidature);
    }

    @GetMapping
    public List<CandidatureStage> consulterToutes(
            JwtAuthenticationToken jwt) {

        if (isManager(jwt)) {
            return service.consulterCandidatures();
        }

        Long studentId = currentStudentId(jwt);

        return service.consulterCandidatures().stream()
                .filter(c -> Objects.equals(
                        c.getEtudiantId(),
                        studentId))
                .toList();
    }

    @GetMapping("/{id}")
    public CandidatureStage consulter(
            @PathVariable Long id,
            JwtAuthenticationToken jwt) {

        return verifierAcces(id, jwt);
    }

    @PutMapping("/{id}")
    public CandidatureStage modifier(
            @PathVariable Long id,
            @RequestBody CandidatureStage candidature,
            JwtAuthenticationToken jwt) {

        verifierAcces(id, jwt);

        return service.modifierCandidature(id, candidature);
    }

    @DeleteMapping("/{id}")
    public void annuler(
            @PathVariable Long id,
            JwtAuthenticationToken jwt) {

        CandidatureStage candidature = verifierAcces(id, jwt);

        if (!isManager(jwt) &&
                candidature.getStatut() != StatutCandidature.EN_ATTENTE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seule une candidature en attente peut etre annulee"
            );
        }

        service.annulerCandidature(id);
    }

    @PutMapping("/{id}/accepter")
    public CandidatureStage accepter(@PathVariable Long id) {
        return service.accepterCandidature(id);
    }

    @PutMapping("/{id}/refuser")
    public CandidatureStage refuser(@PathVariable Long id) {
        return service.refuserCandidature(id);
    }
}