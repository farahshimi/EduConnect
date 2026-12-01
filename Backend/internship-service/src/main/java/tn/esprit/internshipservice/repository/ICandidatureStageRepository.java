package tn.esprit.internshipservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.internshipservice.entity.CandidatureStage;

public interface ICandidatureStageRepository extends JpaRepository<CandidatureStage, Long> {
}