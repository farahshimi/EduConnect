package tn.esprit.educonnect.studentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.educonnect.studentservice.entity.AdhesionAcceptee;

import java.util.List;

public interface AdhesionAccepteeRepository extends JpaRepository<AdhesionAcceptee, String> {

    List<AdhesionAcceptee> findByEtudiantIdOrderByDateAcceptationDesc(Long etudiantId);
}
