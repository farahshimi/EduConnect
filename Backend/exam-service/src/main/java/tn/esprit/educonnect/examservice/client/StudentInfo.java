package tn.esprit.educonnect.examservice.client;

/**
 * Informations minimales d'un étudiant vérifiées auprès du Student Service.
 */
public record StudentInfo(
        Long idEtudiant,
        String keycloakId,
        String classe,
        String nom,
        String prenom
) {
}
