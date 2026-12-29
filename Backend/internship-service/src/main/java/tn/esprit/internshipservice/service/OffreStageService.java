package tn.esprit.internshipservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.internshipservice.entity.OffreStage;
import tn.esprit.internshipservice.enums.StatutOffre;
import tn.esprit.internshipservice.repository.IOffreStageRepository;
import tn.esprit.internshipservice.event.StageEventPublisher;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OffreStageService {

    private final IOffreStageRepository repository;
    private final StageEventPublisher eventPublisher;

    public OffreStage creerOffre(OffreStage offre) {

        offre.setIdOffre(null);
        offre.setStatut(StatutOffre.BROUILLON);

        OffreStage offreSauvegardee = repository.save(offre);

        eventPublisher.publierStageCree(
                offreSauvegardee.getIdOffre()
        );

        return offreSauvegardee;
    }

    public List<OffreStage> consulterOffres() {
        return repository.findAll();
    }

    public OffreStage consulterOffre(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Offre introuvable"));
    }

    public OffreStage modifierOffre(Long id, OffreStage details) {
        OffreStage offre = consulterOffre(id);

        offre.setTitre(details.getTitre());
        offre.setEntreprise(details.getEntreprise());
        offre.setDescription(details.getDescription());
        offre.setDomaine(details.getDomaine());
        offre.setLocalisation(details.getLocalisation());
        offre.setDureeMois(details.getDureeMois());
        offre.setDateLimite(details.getDateLimite());

        return repository.save(offre);
    }

    public OffreStage publierOffre(Long id) {
        OffreStage offre = consulterOffre(id);
        offre.setStatut(StatutOffre.PUBLIEE);
        return repository.save(offre);
    }

    public void supprimerOffre(Long id) {
        OffreStage offre = consulterOffre(id);
        repository.delete(offre);
    }
}