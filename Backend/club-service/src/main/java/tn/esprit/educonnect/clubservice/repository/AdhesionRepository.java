package tn.esprit.educonnect.clubservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.educonnect.clubservice.entity.Adhesion;
import tn.esprit.educonnect.clubservice.entity.StatutAdhesion;

import java.util.List;

public interface AdhesionRepository extends JpaRepository<Adhesion, Long> {
    boolean existsByClub_IdClubAndEtudiantId(Long clubId, Long etudiantId);
    List<Adhesion> findByClub_IdClub(Long clubId);
    List<Adhesion> findByEtudiantId(Long etudiantId);
    long countByStatut(StatutAdhesion statut);
}
