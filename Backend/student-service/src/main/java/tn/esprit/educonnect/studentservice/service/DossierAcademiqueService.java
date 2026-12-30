
package tn.esprit.educonnect.studentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.educonnect.studentservice.entity.*;
import tn.esprit.educonnect.studentservice.exception.DossierAcademiqueNotFoundException;
import tn.esprit.educonnect.studentservice.repository.*;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DossierAcademiqueService {

    private final DossierAcademiqueRepository dossierRepository;
    private final EtudiantRepository etudiantRepository;

    public DossierAcademique create(Long etudiantId,
                                    DossierAcademique dossier) {

        tn.esprit.educonnect.studentservice.entity.Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() ->
                        new RuntimeException("Etudiant introuvable"));

        if (dossierRepository.existsByEtudiant_IdEtudiant(etudiantId)) {
            throw new RuntimeException("Dossier déjà existant");
        }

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
                        new RuntimeException("Dossier introuvable"));

        existing.setNiveau(updated.getNiveau());
        existing.setSpecialite(updated.getSpecialite());
        existing.setClasse(updated.getClasse());
        existing.setAnneeUniversitaire(
                updated.getAnneeUniversitaire()
        );
        existing.setStatut(updated.getStatut());

        return dossierRepository.save(existing);
    }

    public void delete(Long id) {
        DossierAcademique dossier = dossierRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Dossier introuvable"));

        dossierRepository.delete(dossier);
    }
}
