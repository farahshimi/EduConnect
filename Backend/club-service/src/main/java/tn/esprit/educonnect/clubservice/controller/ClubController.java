package tn.esprit.educonnect.clubservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.educonnect.clubservice.dto.ClubStatsResponse;
import tn.esprit.educonnect.clubservice.entity.Adhesion;
import tn.esprit.educonnect.clubservice.entity.Club;
import tn.esprit.educonnect.clubservice.service.ClubService;

import java.util.List;

@RestController
@RequestMapping("/api/clubs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ClubController {
    private final ClubService clubService;

    @GetMapping
    public List<Club> getAll() {
        return clubService.getAll();
    }

    @GetMapping("/stats")
    public ClubStatsResponse getStats() {
        return clubService.getStats();
    }

    @GetMapping("/categorie/{categorie}")
    public List<Club> getByCategory(@PathVariable String categorie) {
        return clubService.getByCategory(categorie);
    }

    @GetMapping("/{id}")
    public Club getById(@PathVariable Long id) {
        return clubService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Club create(@Valid @RequestBody Club club) {
        return clubService.create(club);
    }

    @PutMapping("/{id}")
    public Club update(@PathVariable Long id, @Valid @RequestBody Club club) {
        return clubService.update(id, club);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        clubService.delete(id);
    }

    @GetMapping("/{id}/adhesions")
    public List<Adhesion> getAdhesions(@PathVariable Long id) {
        return clubService.getAdhesionsByClub(id);
    }
}
