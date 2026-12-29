package tn.esprit.internshipservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.internshipservice.entity.OffreStage;
import tn.esprit.internshipservice.enums.StatutOffre;
import tn.esprit.internshipservice.service.OffreStageService;

import java.util.List;

@RestController
@RequestMapping("/api/offres")
@RequiredArgsConstructor
public class OffreStageController {

    private final OffreStageService service;

    private boolean isStaff(JwtAuthenticationToken jwt) {

        return jwt.getAuthorities().stream()
                .anyMatch(a -> List.of(
                        "ROLE_ADMIN",
                        "ROLE_ENSEIGNANT",
                        "ROLE_RESPONSABLE_UNIVERSITAIRE"
                ).contains(a.getAuthority()));
    }

    @PostMapping
    public OffreStage creer(@RequestBody OffreStage offre) {
        return service.creerOffre(offre);
    }

    @GetMapping
    public List<OffreStage> consulterToutes(
            JwtAuthenticationToken jwt) {

        if (isStaff(jwt)) {
            return service.consulterOffres();
        }

        return service.consulterOffres().stream()
                .filter(offre ->
                        offre.getStatut() == StatutOffre.PUBLIEE)
                .toList();
    }

    @GetMapping("/{id}")
    public OffreStage consulter(
            @PathVariable Long id,
            JwtAuthenticationToken jwt) {

        OffreStage offre = service.consulterOffre(id);

        if (!isStaff(jwt) &&
                offre.getStatut() != StatutOffre.PUBLIEE) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette offre n'est pas publiee"
            );
        }

        return offre;
    }

    @PutMapping("/{id}")
    public OffreStage modifier(
            @PathVariable Long id,
            @RequestBody OffreStage offre) {

        return service.modifierOffre(id, offre);
    }

    @PutMapping("/{id}/publier")
    public OffreStage publier(@PathVariable Long id) {
        return service.publierOffre(id);
    }

    @DeleteMapping("/{id}")
    public void supprimer(@PathVariable Long id) {
        service.supprimerOffre(id);
    }
}