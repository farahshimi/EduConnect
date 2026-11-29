package tn.esprit.educonnect.examservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.educonnect.examservice.dto.ExamenRequest;
import tn.esprit.educonnect.examservice.dto.ExamenResponse;
import tn.esprit.educonnect.examservice.dto.StatistiquesExamenResponse;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.service.ExamenService;
import tn.esprit.educonnect.examservice.service.StatistiquesService;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * API REST de gestion des examens (MS3).
 */
@RestController
@RequestMapping("/api/examens")
@RequiredArgsConstructor
@Tag(name = "Examens", description = "Planification, consultation et statistiques des examens")
@SecurityRequirement(name = "bearerAuth")
public class ExamenController {

    private final ExamenService examenService;
    private final StatistiquesService statistiquesService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ETUDIANT','ENSEIGNANT','ADMIN','RESPONSABLE_UNIVERSITAIRE')")
    @Operation(
            summary = "Lister / rechercher les examens",
            description = """
                    Filtres optionnels : matière, classe, date, type et recherche libre.
                    Un étudiant ne reçoit que les examens de sa propre classe.
                    """
    )
    public List<ExamenResponse> lister(
            @RequestParam(required = false) String matiere,
            @RequestParam(required = false) String classe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) TypeExamen typeExamen,
            @RequestParam(name = "type", required = false) TypeExamen type,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String recherche
    ) {
        TypeExamen typeEffectif = typeExamen != null ? typeExamen : type;
        String rechercheEffective = (q != null && !q.isBlank()) ? q : recherche;
        return examenService.lister(matiere, classe, date, typeEffectif, rechercheEffective);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ETUDIANT','ENSEIGNANT','ADMIN','RESPONSABLE_UNIVERSITAIRE')")
    @Operation(summary = "Consulter un examen")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Examen trouvé"),
            @ApiResponse(responseCode = "403", description = "Examen d'une autre classe pour un étudiant"),
            @ApiResponse(responseCode = "404", description = "Examen inexistant")
    })
    public ExamenResponse consulter(@PathVariable Long id) {
        return examenService.consulter(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN')")
    @Operation(summary = "Planifier un examen")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Examen créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "409", description = "Conflit de salle")
    })
    public ResponseEntity<ExamenResponse> creer(@Valid @RequestBody ExamenRequest request) {
        ExamenResponse response = examenService.creer(request);
        return ResponseEntity
                .created(URI.create("/api/examens/" + response.idExamen()))
                .body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN')")
    @Operation(summary = "Modifier un examen")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Examen modifié"),
            @ApiResponse(responseCode = "404", description = "Examen inexistant"),
            @ApiResponse(responseCode = "409", description = "Conflit de salle")
    })
    public ExamenResponse modifier(@PathVariable Long id, @Valid @RequestBody ExamenRequest request) {
        return examenService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un examen et ses résultats")
    public void supprimer(@PathVariable Long id) {
        examenService.supprimer(id);
    }

    @GetMapping("/{id}/statistiques")
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN','RESPONSABLE_UNIVERSITAIRE')")
    @Operation(summary = "Statistiques d'un examen")
    public StatistiquesExamenResponse statistiques(@PathVariable Long id) {
        return statistiquesService.statistiquesExamen(id);
    }
}
