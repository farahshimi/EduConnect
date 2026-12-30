package tn.esprit.educonnect.examservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Projection du dossier académique exposé par le Student Service (MS2).
 * C'est ce dossier qui porte l'attribut {@code classe}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DossierAcademiqueDto(String classe) {
}
