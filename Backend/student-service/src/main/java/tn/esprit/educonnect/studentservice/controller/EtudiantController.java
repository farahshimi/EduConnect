
package tn.esprit.educonnect.studentservice.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.educonnect.studentservice.dto.EtudiantExamensResponse;
import tn.esprit.educonnect.studentservice.entity.AdhesionAcceptee;
import tn.esprit.educonnect.studentservice.entity.Etudiant;
import tn.esprit.educonnect.studentservice.service.EtudiantExamensService;
import tn.esprit.educonnect.studentservice.service.EtudiantService;
import tn.esprit.educonnect.studentservice.service.AdhesionAccepteeService;

import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
@RequiredArgsConstructor
public class EtudiantController {

    private final EtudiantService service;
    private final EtudiantExamensService examensService;
    private final AdhesionAccepteeService adhesionAccepteeService;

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

    @GetMapping("/{id}/examens")
    @Operation(
            summary = "Lister les examens de la classe de l'étudiant",
            description = "Student récupère le dossier académique puis appelle Exam Service par HTTP synchrone avec OpenFeign et transmet le JWT de l'appelant."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Examens retournés par Exam Service"),
            @ApiResponse(responseCode = "404", description = "Étudiant ou dossier académique introuvable"),
            @ApiResponse(responseCode = "503", description = "Exam Service indisponible")
    })
    public EtudiantExamensResponse getExamens(
            @PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return examensService.getExamens(id, authorization);
    }

    @GetMapping("/{id}/adhesions-club")
    @Operation(
            summary = "Lister les adhésions club acceptées reçues par RabbitMQ",
            description = "Retourne les événements adhesion.acceptee consommés de manière asynchrone depuis Club Service."
    )
    public List<AdhesionAcceptee> getAdhesionsClub(@PathVariable Long id) {
        return adhesionAccepteeService.getByEtudiant(id);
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
