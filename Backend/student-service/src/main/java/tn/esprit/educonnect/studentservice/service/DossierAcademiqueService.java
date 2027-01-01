
package tn.esprit.educonnect.studentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import tn.esprit.educonnect.studentservice.entity.*;
import tn.esprit.educonnect.studentservice.exception.DossierAcademiqueNotFoundException;
import tn.esprit.educonnect.studentservice.repository.*;

@Service
@RequiredArgsConstructor
public class DossierAcademiqueService {

    private final DossierAcademiqueRepository dossierRepository;
    private final EtudiantRepository etudiantRepository;

    public DossierAcademique create(Long etudiantId,
                                    DossierAcademique dossier) {

        tn.esprit.educonnect.studentservice.entity.Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Etudiant introuvable"));

        if (dossierRepository.existsByEtudiant_IdEtudiant(etudiantId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Dossier déjà existant");
        }

        dossier.setIdDossier(null);
        dossier.setEtudiant(etudiant);

        return dossierRepository.save(dossier);
    }

    public DossierAcademique getByEtudiant(Long etudiantId) {
        return dossierRepository
                .findByEtudiant_IdEtudiant(etudiantId)
                .orElseThrow(() -> new DossierAcademiqueNotFoundException(etudiantId));
    }

    public DossierAcademique update(Long id,
                                    DossierAcademique updated) {

        DossierAcademique existing = dossierRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Dossier introuvable"));

        existing.setNiveau(updated.getNiveau());
        existing.setSpecialite(updated.getSpecialite());
        existing.setClasse(updated.getClasse());
        existing.setAnneeUniversitaire(
                updated.getAnneeUniversitaire()
        );
        existing.setStatut(updated.getStatut());

        return dossierRepository.save(existing);
    }

    @org.springframework.transaction.annotation.Transactional
    public void delete(Long id) {
        DossierAcademique dossier = dossierRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Dossier introuvable"));

        dossier.getEtudiant().setDossierAcademique(null);
        dossierRepository.delete(dossier);
    }
}
