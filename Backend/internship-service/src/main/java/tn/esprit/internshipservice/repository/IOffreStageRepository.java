package tn.esprit.internshipservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.internshipservice.entity.OffreStage;

public interface IOffreStageRepository extends JpaRepository<OffreStage, Long> {
}