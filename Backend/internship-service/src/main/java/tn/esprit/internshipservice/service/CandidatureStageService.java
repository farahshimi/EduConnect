package tn.esprit.internshipservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.internshipservice.entity.CandidatureStage;
import tn.esprit.internshipservice.entity.OffreStage;
import tn.esprit.internshipservice.enums.StatutCandidature;
import tn.esprit.internshipservice.enums.StatutOffre;
import tn.esprit.internshipservice.repository.ICandidatureStageRepository;
import tn.esprit.internshipservice.repository.IOffreStageRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CandidatureStageService {

    private final ICandidatureStageRepository candidatureRepository;
    private final IOffreStageRepository offreRepository;

    @Transactional
    public CandidatureStage postuler(Long offreId, CandidatureStage candidature) {

        OffreStage offre = offreRepository.findById(offreId)
                .orElseThrow(() ->
                        new RuntimeException("Offre introuvable"));

        if (offre.getStatut() != StatutOffre.PUBLIEE) {
            throw new IllegalStateException(
                    "Impossible de postuler : offre non publiee");
        }

        if (offre.getDateLimite() != null &&
                offre.getDateLimite().isBefore(LocalDate.now())) {
            throw new IllegalStateException(
                    "La date limite de candidature est depassee");
        }

        candidature.setIdCandidature(null);
        candidature.setOffreStage(offre);
        candidature.setDateCandidature(LocalDate.now());
        candidature.setStatut(StatutCandidature.EN_ATTENTE);

        return candidatureRepository.save(candidature);
    }

    public List<CandidatureStage> consulterCandidatures() {
        return candidatureRepository.findAll();
    }

    public CandidatureStage consulterCandidature(Long id) {
        return candidatureRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Candidature introuvable"));
    }

    @Transactional
    public CandidatureStage modifierCandidature(
            Long id, CandidatureStage details) {

        CandidatureStage candidature = consulterCandidature(id);

        if (candidature.getStatut() != StatutCandidature.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Seule une candidature en attente peut etre modifiee");
        }

        candidature.setCvUrl(details.getCvUrl());

        return candidatureRepository.save(candidature);
    }

    @Transactional
    public void annulerCandidature(Long id) {
        CandidatureStage candidature = consulterCandidature(id);
        candidatureRepository.delete(candidature);
    }

    // Accepter une candidature

    @Transactional
    public CandidatureStage accepterCandidature(Long id) {

        CandidatureStage candidature = consulterCandidature(id);

        if (candidature.getStatut() != StatutCandidature.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Cette candidature a deja ete traitee");
        }

        candidature.setStatut(StatutCandidature.ACCEPTEE);

        return candidatureRepository.save(candidature);
    }

    // Refuser une candidature

    @Transactional
    public CandidatureStage refuserCandidature(Long id) {

        CandidatureStage candidature = consulterCandidature(id);

        if (candidature.getStatut() != StatutCandidature.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Cette candidature a deja ete traitee");
        }

        candidature.setStatut(StatutCandidature.REFUSEE);

        return candidatureRepository.save(candidature);
    }
}