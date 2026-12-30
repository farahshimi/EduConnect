package tn.esprit.educonnect.examservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Projection du DTO Etudiant exposé par le Student Service (MS2).
 * Aucune dépendance de compilation vers le code du MS2.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EtudiantDto(Long idEtudiant, String nom, String prenom, String keycloakId) {
}
