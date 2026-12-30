package tn.esprit.educonnect.studentservice.exception;

public class DossierAcademiqueNotFoundException extends RuntimeException {

    public DossierAcademiqueNotFoundException(Long etudiantId) {
        super("Aucun dossier académique n'existe pour l'étudiant " + etudiantId + ".");
    }
}
