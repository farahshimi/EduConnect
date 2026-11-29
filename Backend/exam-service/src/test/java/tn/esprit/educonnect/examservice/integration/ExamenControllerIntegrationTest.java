package tn.esprit.educonnect.examservice.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExamenControllerIntegrationTest extends AbstractIntegrationTest {

    @Test
    void creationExamenValide_retourne201() throws Exception {
        String corps = examenJson("Architecture", "Amphi A", "GL3-A", "09:00", 120, "PARTIEL");

        mockMvc.perform(post("/api/examens")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/examens/")))
                .andExpect(jsonPath("$.idExamen").isNumber())
                .andExpect(jsonPath("$.matiere").value("Architecture"))
                .andExpect(jsonPath("$.salle").value("Amphi A"))
                .andExpect(jsonPath("$.classe").value("GL3-A"))
                .andExpect(jsonPath("$.typeExamen").value("PARTIEL"));

        assertThat(examenRepository.count()).isEqualTo(1);
    }

    @Test
    void modificationExamen_retourne200() throws Exception {
        Examen examen = creerExamen("Ancienne matière", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 60, TypeExamen.PARTIEL);
        String corps = examenJson("Nouvelle matière", "Amphi A", "GL3-A", "09:00", 90, "PARTIEL");

        mockMvc.perform(put("/api/examens/{id}", examen.getIdExamen())
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matiere").value("Nouvelle matière"))
                .andExpect(jsonPath("$.dureeMinutes").value(90));

        Examen misAJour = examenRepository.findById(examen.getIdExamen()).orElseThrow();
        assertThat(misAJour.getMatiere()).isEqualTo("Nouvelle matière");
        assertThat(misAJour.getDureeMinutes()).isEqualTo(90);
    }

    @Test
    void suppressionExamen_supprimeAussiLesResultats_retourne204() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        creerResultat(examen, 10L, 12.0, StatutPublication.NON_PUBLIE);

        mockMvc.perform(delete("/api/examens/{id}", examen.getIdExamen())
                        .with(enseignant()))
                .andExpect(status().isNoContent());

        assertThat(examenRepository.count()).isZero();
        assertThat(resultatExamenRepository.count()).isZero();
    }

    @Test
    void conflitDeSalle_retourne409() throws Exception {
        creerExamen("BDD", "Amphi A", "GL3-B", LocalTime.of(9, 0), 120, TypeExamen.FINAL);
        String corps = examenJson("Architecture", "Amphi A", "GL3-A", "10:00", 60, "PARTIEL");

        mockMvc.perform(post("/api/examens")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLIT_SALLE"))
                .andExpect(jsonPath("$.details.idExamenEnConflit").isNumber());

        assertThat(examenRepository.count()).isEqualTo(1);
    }

    @Test
    void aucunConflitSiLesHorairesNeSeChevauchentPas_retourne201() throws Exception {
        creerExamen("BDD", "Amphi A", "GL3-B", LocalTime.of(9, 0), 60, TypeExamen.FINAL);
        String corps = examenJson("Architecture", "Amphi A", "GL3-A", "10:00", 60, "PARTIEL");

        mockMvc.perform(post("/api/examens")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isCreated());

        assertThat(examenRepository.count()).isEqualTo(2);
    }

    @Test
    void etudiant_nePeutPasCreerUnExamen_retourne403() throws Exception {
        String corps = examenJson("Architecture", "Amphi A", "GL3-A", "09:00", 120, "PARTIEL");

        mockMvc.perform(post("/api/examens")
                        .with(etudiant(10L, "GL3-A"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isForbidden());

        assertThat(examenRepository.count()).isZero();
    }

    @Test
    void requeteSansJeton_retourne401() throws Exception {
        mockMvc.perform(get("/api/examens"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void examenInexistant_retourne404() throws Exception {
        mockMvc.perform(get("/api/examens/{id}", 999L)
                        .with(enseignant()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMEN_INTROUVABLE"));
    }

    @Test
    void etudiant_neConsultePasUnExamenDUneAutreClasse_retourne403() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-B",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);

        mockMvc.perform(get("/api/examens/{id}", examen.getIdExamen())
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCES_EXAMEN_REFUSE"));
    }

    @Test
    void etudiant_neListeQueLesExamensDeSaClasse() throws Exception {
        creerExamen("Architecture", "Amphi A", "GL3-A", LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        creerExamen("BDD", "Salle B12", "GL3-B", LocalTime.of(14, 0), 90, TypeExamen.FINAL);

        mockMvc.perform(get("/api/examens")
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].classe").value("GL3-A"));
    }

    @Test
    void donneesInvalides_retourne400() throws Exception {
        String corps = """
                {
                  "matiere": "",
                  "dateExamen": null,
                  "heureDebut": null,
                  "dureeMinutes": 0,
                  "salle": "",
                  "classe": "",
                  "typeExamen": null
                }
                """;

        mockMvc.perform(post("/api/examens")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ECHOUEE"));
    }
}
