package tn.esprit.internshipservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.internshipservice.entity.CandidatureStage;
import tn.esprit.internshipservice.service.CandidatureStageService;

import java.util.List;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureStageController {

    private final CandidatureStageService service;

    @PostMapping("/offre/{offreId}")
    public CandidatureStage postuler(
            @PathVariable Long offreId,
            @RequestBody CandidatureStage candidature) {
        return service.postuler(offreId, candidature);
    }

    @GetMapping
    public List<CandidatureStage> consulterToutes() {
        return service.consulterCandidatures();
    }

    @GetMapping("/{id}")
    public CandidatureStage consulter(@PathVariable Long id) {
        return service.consulterCandidature(id);
    }

    @PutMapping("/{id}")
    public CandidatureStage modifier(
            @PathVariable Long id,
            @RequestBody CandidatureStage candidature) {
        return service.modifierCandidature(id, candidature);
    }

    @DeleteMapping("/{id}")
    public void annuler(@PathVariable Long id) {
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