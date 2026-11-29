package tn.esprit.educonnect.examservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tn.esprit.educonnect.examservice.entity.Examen;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExamenRepository extends JpaRepository<Examen, Long>, JpaSpecificationExecutor<Examen> {

    /**
     * Examens d'une même salle et d'une même date, en excluant éventuellement
     * l'examen en cours de modification.
     */
    List<Examen> findBySalleIgnoreCaseAndDateExamen(String salle, LocalDate dateExamen);

    List<Examen> findBySalleIgnoreCaseAndDateExamenAndIdExamenNot(
            String salle,
            LocalDate dateExamen,
            Long idExamen
    );

    List<Examen> findByClasseIgnoreCaseOrderByDateExamenAscHeureDebutAsc(String classe);
}
