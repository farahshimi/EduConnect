package tn.esprit.educonnect.examservice.integration;

import org.junit.jupiter.api.Test;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatistiquesControllerIntegrationTest extends AbstractIntegrationTest {

    @Test
    void statistiquesExamen_calculeMoyenneEtTauxDeReussite() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        creerResultat(examen, 10L, 12.0, StatutPublication.PUBLIE);
        creerResultat(examen, 11L, 8.0, StatutPublication.PUBLIE);
        creerResultat(examen, 12L, 4.0, StatutPublication.NON_PUBLIE);

        mockMvc.perform(get("/api/examens/{id}/statistiques", examen.getIdExamen())
                        .with(enseignant()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examenId").value(examen.getIdExamen()))
                .andExpect(jsonPath("$.matiere").value("Architecture"))
                .andExpect(jsonPath("$.classe").value("GL3-A"))
                .andExpect(jsonPath("$.nombreResultats").value(3))
                .andExpect(jsonPath("$.nombreResultatsPublies").value(2))
                .andExpect(jsonPath("$.moyenne").value(8.0))
                .andExpect(jsonPath("$.moyennePubliee").value(10.0))
                .andExpect(jsonPath("$.nombreReussis").value(1))
                .andExpect(jsonPath("$.nombreEchoues").value(1))
                .andExpect(jsonPath("$.tauxReussite").value(50.0))
                .andExpect(jsonPath("$.noteMin").value(4.0))
                .andExpect(jsonPath("$.noteMax").value(12.0));
    }

    @Test
    void statistiquesExamenInexistant_retourne404() throws Exception {
        mockMvc.perform(get("/api/examens/{id}/statistiques", 999L)
                        .with(enseignant()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMEN_INTROUVABLE"));
    }

    @Test
    void etudiant_neConsultePasLesStatistiques_retourne403() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);

        mockMvc.perform(get("/api/examens/{id}/statistiques", examen.getIdExamen())
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isForbidden());
    }
}
