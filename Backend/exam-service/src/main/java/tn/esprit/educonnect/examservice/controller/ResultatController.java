package tn.esprit.educonnect.examservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.educonnect.examservice.dto.ResultatRequest;
import tn.esprit.educonnect.examservice.dto.ResultatResponse;
import tn.esprit.educonnect.examservice.dto.ResultatUpdateRequest;
import tn.esprit.educonnect.examservice.service.ResultatService;

import java.net.URI;
import java.util.List;

/**
 * API REST de gestion des résultats.
 */
@RestController
@RequestMapping("/api/resultats")
@RequiredArgsConstructor
@Tag(name = "Résultats", description = "Saisie, modification, publication et consultation des notes")
@SecurityRequirement(name = "bearerAuth")
public class ResultatController {

    private final ResultatService resultatService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN')")
    @Operation(
            summary = "Saisir une note",
            description = "Avant l'enregistrement, Exam appelle Student de façon synchrone pour vérifier l'existence de l'étudiant et son dossier/classe."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Résultat créé"),
            @ApiResponse(responseCode = "400", description = "Note hors bornes ou classe incompatible"),
            @ApiResponse(responseCode = "409", description = "Résultat déjà existant pour cet étudiant"),
            @ApiResponse(responseCode = "503", description = "Student Service indisponible")
    })
    public ResponseEntity<ResultatResponse> saisir(@Valid @RequestBody ResultatRequest request) {
        ResultatResponse response = resultatService.saisir(request);
        return ResponseEntity
                .created(URI.create("/api/resultats/" + response.idResultat()))
                .body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN')")
    @Operation(summary = "Modifier une note non publiée")
    public ResultatResponse modifier(
            @PathVariable Long id,
            @Valid @RequestBody ResultatUpdateRequest request
    ) {
        return resultatService.modifier(id, request);
    }

    @PatchMapping("/{id}/publier")
    @PreAuthorize("hasAnyRole('ENSEIGNANT','ADMIN')")
    @Operation(summary = "Publier un résultat")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Résultat publié (ou déjà publié)"),
            @ApiResponse(responseCode = "404", description = "Résultat inexistant")
    })
    public ResultatResponse publier(@PathVariable Long id) {
        return resultatService.publier(id);
    }

    @GetMapping("/etudiant/{id}")
    @PreAuthorize("hasAnyRole('ETUDIANT','ENSEIGNANT','ADMIN','RESPONSABLE_UNIVERSITAIRE')")
    @Operation(
            summary = "Consulter les résultats d'un étudiant",
            description = "Un étudiant ne peut consulter que ses propres résultats publiés."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des résultats"),
            @ApiResponse(responseCode = "403", description = "Résultats d'un autre étudiant")
    })
    public List<ResultatResponse> resultatsEtudiant(@PathVariable Long id) {
        return resultatService.listerParEtudiant(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ETUDIANT','ENSEIGNANT','ADMIN','RESPONSABLE_UNIVERSITAIRE')")
    @Operation(summary = "Consulter un résultat")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Résultat trouvé"),
            @ApiResponse(responseCode = "403", description = "Résultat non publié ou appartenant à un autre étudiant")
    })
    public ResultatResponse consulter(@PathVariable Long id) {
        return resultatService.consulter(id);
    }
}
