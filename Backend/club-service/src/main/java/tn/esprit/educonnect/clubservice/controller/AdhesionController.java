package tn.esprit.educonnect.clubservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.educonnect.clubservice.dto.AdhesionRequest;
import tn.esprit.educonnect.clubservice.dto.AdhesionStatusRequest;
import tn.esprit.educonnect.clubservice.entity.Adhesion;
import tn.esprit.educonnect.clubservice.service.AdhesionService;

import java.util.List;

@RestController
@RequestMapping("/api/adhesions")
@RequiredArgsConstructor
public class AdhesionController {
    private final AdhesionService adhesionService;

    @GetMapping
    public List<Adhesion> getAll(
            @RequestParam(required = false) Long etudiantId) {
        return etudiantId == null
                ? adhesionService.getAll()
                : adhesionService.getByStudent(etudiantId);
    }

    @GetMapping("/{id}")
    public Adhesion getById(@PathVariable Long id) {
        return adhesionService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Adhesion request(@Valid @RequestBody AdhesionRequest request) {
        return adhesionService.request(request);
    }

    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasRole('ADMIN')")
    public Adhesion updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdhesionStatusRequest request) {
        return adhesionService.updateStatus(id, request.getStatut());
    }
}
