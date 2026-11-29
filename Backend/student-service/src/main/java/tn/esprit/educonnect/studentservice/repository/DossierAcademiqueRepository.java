
package tn.esprit.educonnect.studentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.educonnect.studentservice.entity.DossierAcademique;

import java.util.Optional;

public interface DossierAcademiqueRepository
        extends JpaRepository<DossierAcademique, Long> {

    Optional<DossierAcademique> findByEtudiant_IdEtudiant(Long id);

    boolean existsByEtudiant_IdEtudiant(Long id);
}
