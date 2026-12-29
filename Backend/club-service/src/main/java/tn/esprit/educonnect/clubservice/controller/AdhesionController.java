package tn.esprit.educonnect.clubservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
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
    public Adhesion request(
            @Valid @RequestBody AdhesionRequest request,
            JwtAuthenticationToken jwt) {

        boolean admin = jwt.getAuthorities().stream()
                .anyMatch(a ->
                        a.getAuthority().equals("ROLE_ADMIN"));

        if (!admin) {

            Object studentId =
                    jwt.getToken().getClaim("etudiantId");

            if (studentId == null) {
                studentId =
                        jwt.getToken().getClaim("studentId");
            }

            if (studentId == null ||
                    !studentId.toString().equals(
                            String.valueOf(request.getEtudiantId()))) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Vous ne pouvez effectuer une adhesion que pour vous-meme"
                );
            }
        }

        return adhesionService.request(request);
    }

    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasRole('ADMIN')")
    public Adhesion updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdhesionStatusRequest request) {

        return adhesionService.updateStatus(
                id,
                request.getStatut()
        );
    }
}