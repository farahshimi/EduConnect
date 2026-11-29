
package tn.esprit.educonnect.studentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.educonnect.studentservice.entity.Etudiant;

import java.util.Optional;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    Optional<Etudiant> findByMatricule(String matricule);

    boolean existsByMatricule(String matricule);

    boolean existsByEmail(String email);
}
