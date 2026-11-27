
package tn.esprit.internshipservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.internshipservice.entity.OffreStage;
import tn.esprit.internshipservice.service.OffreStageService;

import java.util.List;

@RestController
@RequestMapping("/api/offres")
@RequiredArgsConstructor
public class OffreStageController {

    private final OffreStageService service;

    @PostMapping
    public OffreStage creer(@RequestBody OffreStage offre) {
        return service.creerOffre(offre);
    }

    @GetMapping
    public List<OffreStage> consulterToutes() {
        return service.consulterOffres();
    }

    @GetMapping("/{id}")
    public OffreStage consulter(@PathVariable Long id) {
        return service.consulterOffre(id);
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
