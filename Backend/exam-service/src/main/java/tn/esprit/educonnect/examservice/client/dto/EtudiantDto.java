package tn.esprit.educonnect.examservice.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

/**
 * Projection du DTO Etudiant exposé par le Student Service (MS2).
 * Aucune dépendance de compilation vers le code du MS2.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EtudiantDto(
        Long idEtudiant,
        String matricule,
        String nom,
        String prenom,
        String email,
        String telephone,
        LocalDate dateNaissance,
        String keycloakId
) {
}
