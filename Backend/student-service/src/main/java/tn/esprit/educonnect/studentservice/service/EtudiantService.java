
package tn.esprit.educonnect.studentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.educonnect.studentservice.entity.Etudiant;
import tn.esprit.educonnect.studentservice.exception.EtudiantConflictException;
import tn.esprit.educonnect.studentservice.exception.EtudiantNotFoundException;
import tn.esprit.educonnect.studentservice.repository.EtudiantRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EtudiantService {

    private final EtudiantRepository repository;

    public List<Etudiant> getAll() {
        return repository.findAll();
    }

    public Etudiant getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new EtudiantNotFoundException("Étudiant introuvable."));
    }

    public Etudiant create(Etudiant etudiant) {
        if (repository.existsByMatricule(etudiant.getMatricule())) {
            throw new EtudiantConflictException(
                    "MATRICULE_DUPLIQUE",
                    "Ce matricule est déjà attribué à un étudiant."
            );
        }

        if (repository.existsByEmail(etudiant.getEmail())) {
            throw new EtudiantConflictException(
                    "EMAIL_DUPLIQUE",
                    "Cette adresse e-mail est déjà utilisée par un étudiant."
            );
        }

        etudiant.setIdEtudiant(null);
        return repository.save(etudiant);
    }

    public Etudiant update(Long id, Etudiant updated) {
        Etudiant existing = getById(id);

        existing.setMatricule(updated.getMatricule());
        existing.setNom(updated.getNom());
        existing.setPrenom(updated.getPrenom());
        existing.setEmail(updated.getEmail());
        existing.setTelephone(updated.getTelephone());
        existing.setDateNaissance(updated.getDateNaissance());
        existing.setKeycloakId(updated.getKeycloakId());

        return repository.save(existing);
    }

    public void delete(Long id) {
        Etudiant etudiant = getById(id);
        repository.delete(etudiant);
    }

    public Etudiant getByMatricule(String matricule) {
        return repository.findByMatricule(matricule)
                .orElseThrow(() ->
                        new EtudiantNotFoundException("Aucun étudiant ne correspond à ce matricule."));
    }
}
