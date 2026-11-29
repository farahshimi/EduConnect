package tn.esprit.educonnect.clubservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.clubservice.dto.ClubStatsResponse;
import tn.esprit.educonnect.clubservice.entity.Adhesion;
import tn.esprit.educonnect.clubservice.entity.Club;
import tn.esprit.educonnect.clubservice.entity.StatutAdhesion;
import tn.esprit.educonnect.clubservice.entity.StatutClub;
import tn.esprit.educonnect.clubservice.exception.ConflictException;
import tn.esprit.educonnect.clubservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.clubservice.repository.AdhesionRepository;
import tn.esprit.educonnect.clubservice.repository.ClubRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClubService {
    private final ClubRepository clubRepository;
    private final AdhesionRepository adhesionRepository;

    public List<Club> getAll() {
        return clubRepository.findAll();
    }

    public Club getById(Long id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Club introuvable: " + id));
    }

    public List<Club> getByCategory(String category) {
        return clubRepository.findByCategorieIgnoreCase(category);
    }

    public Club create(Club club) {
        if (clubRepository.existsByNomIgnoreCase(club.getNom())) {
            throw new ConflictException("Un club avec ce nom existe deja");
        }
        club.setIdClub(null);
        club.setStatut(club.getStatut() == null ? StatutClub.ACTIF : club.getStatut());
        return clubRepository.save(club);
    }

    public Club update(Long id, Club details) {
        Club club = getById(id);
        if (!club.getNom().equalsIgnoreCase(details.getNom())
                && clubRepository.existsByNomIgnoreCase(details.getNom())) {
            throw new ConflictException("Un club avec ce nom existe deja");
        }
        club.setNom(details.getNom());
        club.setDescription(details.getDescription());
        club.setCategorie(details.getCategorie());
        club.setResponsableId(details.getResponsableId());
        club.setStatut(details.getStatut() == null ? club.getStatut() : details.getStatut());
        return clubRepository.save(club);
    }

    @Transactional
    public void delete(Long id) {
        if (!clubRepository.existsById(id)) {
            throw new ResourceNotFoundException("Club introuvable: " + id);
        }
        clubRepository.deleteById(id);
    }

    public ClubStatsResponse getStats() {
        long nombreClubs = clubRepository.count();
        long clubsActifs = clubRepository.countByStatut(StatutClub.ACTIF);
        long nombreDemandes = adhesionRepository.count();
        long adhesionsAcceptees = adhesionRepository.countByStatut(StatutAdhesion.ACCEPTEE);
        double taux = nombreDemandes == 0
                ? 0.0
                : adhesionsAcceptees * 100.0 / nombreDemandes;
        return new ClubStatsResponse(
                nombreClubs, clubsActifs, nombreDemandes, adhesionsAcceptees, taux);
    }

    public List<Adhesion> getAdhesionsByClub(Long clubId) {
        getById(clubId);
        return adhesionRepository.findByClub_IdClub(clubId);
    }
}
