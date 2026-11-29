
package tn.esprit.educonnect.studentservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.educonnect.studentservice.entity.Etudiant;
import tn.esprit.educonnect.studentservice.service.EtudiantService;

import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EtudiantController {

    private final EtudiantService service;

    // READ : Liste des étudiants
    @GetMapping
    public List<Etudiant> getAll() {
        return service.getAll();
    }

    // READ : Détails d'un étudiant
    @GetMapping("/{id}")
    public Etudiant getById(@PathVariable Long id) {
        return service.getById(id);
    }

    // CREATE : Ajouter un étudiant
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Etudiant create(@Valid @RequestBody Etudiant etudiant) {
        return service.create(etudiant);
    }

    // UPDATE : Modifier un étudiant
    @PutMapping("/{id}")
    public Etudiant update(
            @PathVariable Long id,
            @Valid @RequestBody Etudiant etudiant) {
        return service.update(id, etudiant);
    }

    // DELETE : Supprimer un étudiant
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    // Recherche par matricule
    @GetMapping("/matricule/{matricule}")
    public Etudiant getByMatricule(
            @PathVariable String matricule) {
        return service.getByMatricule(matricule);
    }
}
