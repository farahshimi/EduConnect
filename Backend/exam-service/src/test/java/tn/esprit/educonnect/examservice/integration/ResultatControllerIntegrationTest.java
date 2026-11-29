package tn.esprit.educonnect.examservice.integration;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.entity.ResultatExamen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.event.ResultatPublieEvent;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ResultatControllerIntegrationTest extends AbstractIntegrationTest {

    @Test
    void saisieNoteValide_retourne201EtStatutNonPublie() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);

        mockMvc.perform(post("/api/resultats")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson(examen.getIdExamen(), 10L, 14.5)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idResultat").isNumber())
                .andExpect(jsonPath("$.examenId").value(examen.getIdExamen()))
                .andExpect(jsonPath("$.etudiantId").value(10))
                .andExpect(jsonPath("$.note").value(14.5))
                .andExpect(jsonPath("$.statutPublication").value("NON_PUBLIE"))
                .andExpect(jsonPath("$.datePublication").value(org.hamcrest.Matchers.nullValue()));

        assertThat(resultatExamenRepository.count()).isEqualTo(1);
        verify(studentClient).getEtudiant(10L);
        verify(studentClient).getDossier(10L);
    }

    @Test
    void noteSuperieureA20_retourne400() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);

        mockMvc.perform(post("/api/resultats")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson(examen.getIdExamen(), 10L, 20.5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ECHOUEE"));

        assertThat(resultatExamenRepository.count()).isZero();
    }

    @Test
    void noteNegative_retourne400() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);

        mockMvc.perform(post("/api/resultats")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson(examen.getIdExamen(), 10L, -1.0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ECHOUEE"));

        assertThat(resultatExamenRepository.count()).isZero();
    }

    @Test
    void resultatDuplique_retourne409() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        creerResultat(examen, 10L, 12.0, StatutPublication.NON_PUBLIE);

        mockMvc.perform(post("/api/resultats")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson(examen.getIdExamen(), 10L, 15.0)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESULTAT_DUPLIQUE"));

        assertThat(resultatExamenRepository.count()).isEqualTo(1);
    }

    @Test
    void publication_retourne200EtEmetUnEvenementComplet() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        ResultatExamen resultat = creerResultat(examen, 10L, 14.5, StatutPublication.NON_PUBLIE);

        mockMvc.perform(patch("/api/resultats/{id}/publier", resultat.getIdResultat())
                        .with(enseignant()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statutPublication").value("PUBLIE"))
                .andExpect(jsonPath("$.datePublication").value(LocalDate.now().toString()));

        ResultatExamen publie = resultatExamenRepository.findById(resultat.getIdResultat()).orElseThrow();
        assertThat(publie.getStatutPublication()).isEqualTo(StatutPublication.PUBLIE);
        assertThat(publie.getDatePublication()).isEqualTo(LocalDate.now());

        ArgumentCaptor<ResultatPublieEvent> captor = ArgumentCaptor.forClass(ResultatPublieEvent.class);
        verify(resultatEventPublisher).publier(captor.capture());
        ResultatPublieEvent evenement = captor.getValue();
        assertThat(evenement.eventId()).isNotBlank();
        assertThat(evenement.idResultat()).isEqualTo(resultat.getIdResultat());
        assertThat(evenement.idExamen()).isEqualTo(examen.getIdExamen());
        assertThat(evenement.etudiantId()).isEqualTo(10L);
        assertThat(evenement.matiere()).isEqualTo("Architecture");
        assertThat(evenement.classe()).isEqualTo("GL3-A");
        assertThat(evenement.note()).isEqualTo(14.5);
        assertThat(evenement.datePublication()).isEqualTo(LocalDate.now());
    }

    @Test
    void publication_resteEn200SiLePublisherEchoue() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        ResultatExamen resultat = creerResultat(examen, 10L, 14.5, StatutPublication.NON_PUBLIE);
        doThrow(new RuntimeException("Analytics indisponible"))
                .when(resultatEventPublisher).publier(any(ResultatPublieEvent.class));

        mockMvc.perform(patch("/api/resultats/{id}/publier", resultat.getIdResultat())
                        .with(enseignant()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statutPublication").value("PUBLIE"));
    }

    @Test
    void etudiant_neConsultePasUnResultatNonPublie_retourne403() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        ResultatExamen resultat = creerResultat(examen, 10L, 14.5, StatutPublication.NON_PUBLIE);

        mockMvc.perform(get("/api/resultats/{id}", resultat.getIdResultat())
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RESULTAT_NON_PUBLIE"));
    }

    @Test
    void etudiant_consulteSonPropreResultatPublie_retourne200() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        ResultatExamen resultat = creerResultat(examen, 10L, 14.5, StatutPublication.PUBLIE);

        mockMvc.perform(get("/api/resultats/{id}", resultat.getIdResultat())
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etudiantId").value(10))
                .andExpect(jsonPath("$.statutPublication").value("PUBLIE"));
    }

    @Test
    void etudiant_neConsultePasLesResultatsDUnAutreEtudiant_retourne403() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        creerResultat(examen, 11L, 14.5, StatutPublication.PUBLIE);

        mockMvc.perform(get("/api/resultats/etudiant/{id}", 11L)
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCES_RESULTATS_ETRANGER"));
    }

    @Test
    void etudiant_neConsultePasLeDetailDUneNoteDUnAutreEtudiant_retourne403() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        ResultatExamen resultat = creerResultat(examen, 11L, 14.5, StatutPublication.PUBLIE);

        mockMvc.perform(get("/api/resultats/{id}", resultat.getIdResultat())
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCES_RESULTATS_ETRANGER"));
    }

    @Test
    void etudiant_neRecoitQueSesResultatsPublies() throws Exception {
        Examen examenPublie = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);
        Examen examenNonPublie = creerExamen("BDD", "Salle B12", "GL3-A",
                LocalTime.of(14, 0), 90, TypeExamen.FINAL);
        creerResultat(examenPublie, 10L, 14.5, StatutPublication.PUBLIE);
        creerResultat(examenNonPublie, 10L, 8.0, StatutPublication.NON_PUBLIE);
        creerResultat(examenPublie, 11L, 16.0, StatutPublication.PUBLIE);

        mockMvc.perform(get("/api/resultats/etudiant/{id}", 10L)
                        .with(etudiant(10L, "GL3-A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].etudiantId").value(10))
                .andExpect(jsonPath("$[0].statutPublication").value("PUBLIE"));
    }

    @Test
    void etudiant_nePeutPasSaisirUneNote_retourne403() throws Exception {
        Examen examen = creerExamen("Architecture", "Amphi A", "GL3-A",
                LocalTime.of(9, 0), 120, TypeExamen.PARTIEL);

        mockMvc.perform(post("/api/resultats")
                        .with(etudiant(10L, "GL3-A"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson(examen.getIdExamen(), 10L, 14.5)))
                .andExpect(status().isForbidden());

        assertThat(resultatExamenRepository.count()).isZero();
    }

    @Test
    void saisiePourExamenInexistant_retourne404() throws Exception {
        mockMvc.perform(post("/api/resultats")
                        .with(enseignant())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson(999L, 10L, 14.5)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMEN_INTROUVABLE"));
    }
}
