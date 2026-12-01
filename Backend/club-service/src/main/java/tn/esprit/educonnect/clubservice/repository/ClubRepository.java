package tn.esprit.educonnect.clubservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.educonnect.clubservice.entity.Club;
import tn.esprit.educonnect.clubservice.entity.StatutClub;

import java.util.List;

public interface ClubRepository extends JpaRepository<Club, Long> {
    boolean existsByNomIgnoreCase(String nom);
    List<Club> findByCategorieIgnoreCase(String categorie);
    long countByStatut(StatutClub statut);
}
