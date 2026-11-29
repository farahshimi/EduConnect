package tn.esprit.educonnect.examservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.educonnect.examservice.dto.StatistiquesExamenResponse;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;
import tn.esprit.educonnect.examservice.repository.ResultatExamenRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatistiquesServiceTest {

    @Mock
    private ExamenRepository examenRepository;

    @Mock
    private ResultatExamenRepository resultatRepository;

    @InjectMocks
    private StatistiquesService statistiquesService;

    private final LocalDate dateExamen = LocalDate.of(2026, 12, 15);

    @Test
    void statistiquesExamen_calculeMoyenneTauxReussiteEtBornes() {
        Examen examen = examen(1L, "GL3-A", TypeExamen.PARTIEL);
        when(examenRepository.findById(1L)).thenReturn(Optional.of(examen));
        when(resultatRepository.countByExamen_IdExamen(1L)).thenReturn(4L);
        when(resultatRepository.countByExamen_IdExamenAndStatutPublication(1L, StatutPublication.PUBLIE))
                .thenReturn(3L);
        when(resultatRepository.countByExamen_IdExamenAndStatutPublicationAndNoteGreaterThanEqual(
                1L, StatutPublication.PUBLIE, 10.0))
                .thenReturn(2L);
        when(resultatRepository.moyenneParExamen(1L)).thenReturn(12.345);
        when(resultatRepository.moyenneParExamenEtStatut(1L, StatutPublication.PUBLIE))
                .thenReturn(13.333);
        when(resultatRepository.noteMinimaleParExamen(1L)).thenReturn(8.0);
        when(resultatRepository.noteMaximaleParExamen(1L)).thenReturn(18.0);

        StatistiquesExamenResponse statistiques = statistiquesService.statistiquesExamen(1L);

        assertThat(statistiques.examenId()).isEqualTo(1L);
        assertThat(statistiques.matiere()).isEqualTo("Architecture");
        assertThat(statistiques.classe()).isEqualTo("GL3-A");
        assertThat(statistiques.nombreResultats()).isEqualTo(4);
        assertThat(statistiques.nombreResultatsPublies()).isEqualTo(3);
        assertThat(statistiques.moyenne()).isEqualTo(12.35);
        assertThat(statistiques.moyennePubliee()).isEqualTo(13.33);
        assertThat(statistiques.nombreReussis()).isEqualTo(2);
        assertThat(statistiques.nombreEchoues()).isEqualTo(1);
        assertThat(statistiques.tauxReussite()).isEqualTo(66.67);
        assertThat(statistiques.noteMin()).isEqualTo(8.0);
        assertThat(statistiques.noteMax()).isEqualTo(18.0);
    }

    @Test
    void statistiquesExamen_sansResultatPublie_retourneUnTauxNul() {
        Examen examen = examen(1L, "GL3-A", TypeExamen.FINAL);
        when(examenRepository.findById(1L)).thenReturn(Optional.of(examen));
        when(resultatRepository.countByExamen_IdExamen(1L)).thenReturn(2L);
        when(resultatRepository.countByExamen_IdExamenAndStatutPublication(1L, StatutPublication.PUBLIE))
                .thenReturn(0L);
        when(resultatRepository.moyenneParExamen(1L)).thenReturn(9.0);
        when(resultatRepository.moyenneParExamenEtStatut(1L, StatutPublication.PUBLIE)).thenReturn(null);
        when(resultatRepository.noteMinimaleParExamen(1L)).thenReturn(7.0);
        when(resultatRepository.noteMaximaleParExamen(1L)).thenReturn(11.0);

        StatistiquesExamenResponse statistiques = statistiquesService.statistiquesExamen(1L);

        assertThat(statistiques.nombreResultatsPublies()).isZero();
        assertThat(statistiques.nombreReussis()).isZero();
        assertThat(statistiques.nombreEchoues()).isZero();
        assertThat(statistiques.moyennePubliee()).isNull();
        assertThat(statistiques.tauxReussite()).isZero();
    }

    @Test
    void statistiquesExamen_inexistant_retourne404() {
        when(examenRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> statistiquesService.statistiquesExamen(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(resultatRepository, never()).countByExamen_IdExamen(any());
    }

    private Examen examen(Long id, String classe, TypeExamen typeExamen) {
        return Examen.builder()
                .idExamen(id)
                .matiere("Architecture")
                .dateExamen(dateExamen)
                .heureDebut(LocalTime.of(9, 0))
                .dureeMinutes(120)
                .salle("Amphi A")
                .classe(classe)
                .typeExamen(typeExamen)
                .build();
    }
}
