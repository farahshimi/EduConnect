
package tn.esprit.educonnect.studentservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.educonnect.studentservice.entity.DossierAcademique;
import tn.esprit.educonnect.studentservice.service.DossierAcademiqueService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DossierAcademiqueController {

    private final DossierAcademiqueService service;

    // CREATE : Créer un dossier pour un étudiant
    @PostMapping("/etudiants/{id}/dossier")
    @ResponseStatus(HttpStatus.CREATED)
    public DossierAcademique create(
            @PathVariable Long id,
            @Valid @RequestBody DossierAcademique dossier) {
        return service.create(id, dossier);
    }

    // READ : Consulter le dossier d'un étudiant
    @GetMapping("/etudiants/{id}/dossier")
    public DossierAcademique getByEtudiant(
            @PathVariable Long id) {
        return service.getByEtudiant(id);
    }

    // UPDATE : Modifier un dossier
    @PutMapping("/dossiers/{id}")
    public DossierAcademique update(
            @PathVariable Long id,
            @Valid @RequestBody DossierAcademique dossier) {
        return service.update(id, dossier);
    }

    // DELETE : Supprimer un dossier
    @DeleteMapping("/dossiers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
