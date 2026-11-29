package tn.esprit.educonnect.examservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tn.esprit.educonnect.examservice.dto.ExamenRequest;
import tn.esprit.educonnect.examservice.dto.ExamenResponse;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.exception.BadRequestException;
import tn.esprit.educonnect.examservice.exception.ConflictException;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.examservice.mapper.ExamenMapper;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;
import tn.esprit.educonnect.examservice.repository.ResultatExamenRepository;
import tn.esprit.educonnect.examservice.security.CurrentUserService;
import tn.esprit.educonnect.examservice.security.StudentIdentityService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamenServiceTest {

    @Mock
    private ExamenRepository examenRepository;

    @Mock
    private ResultatExamenRepository resultatExamenRepository;

    @Mock
    private ExamenMapper examenMapper;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private StudentIdentityService studentIdentityService;

    @InjectMocks
    private ExamenService examenService;

    private final LocalDate date = LocalDate.of(2026, 12, 15);

    @Test
    void creerExamenValide_enregistreLExamen() {
        ExamenRequest request = new ExamenRequest(
                "Architecture", date, LocalTime.of(9, 0), 120, "Amphi A", "GL3-A", TypeExamen.PARTIEL);
        Examen entite = Examen.builder()
                .matiere("Architecture").dateExamen(date).heureDebut(LocalTime.of(9, 0))
                .dureeMinutes(120).salle("Amphi A").classe("GL3-A").typeExamen(TypeExamen.PARTIEL)
                .build();
        ExamenResponse response = new ExamenResponse(
                1L, "Architecture", date, LocalTime.of(9, 0), 120, LocalTime.of(11, 0),
                "Amphi A", "GL3-A", TypeExamen.PARTIEL);

        when(examenRepository.findBySalleIgnoreCaseAndDateExamen("Amphi A", date)).thenReturn(List.of());
        when(examenMapper.toEntity(request)).thenReturn(entite);
        when(examenRepository.save(entite)).thenReturn(entite);
        when(examenMapper.toResponse(entite)).thenReturn(response);

        ExamenResponse resultat = examenService.creer(request);

        assertThat(resultat.idExamen()).isEqualTo(1L);
        verify(examenRepository).save(entite);
    }

    @Test
    void creerExamen_conflitDeSalle_retourne409() {
        Examen existant = Examen.builder()
                .idExamen(7L).matiere("BDD").dateExamen(date).heureDebut(LocalTime.of(9, 0))
                .dureeMinutes(120).salle("Amphi A").classe("GL3-B").typeExamen(TypeExamen.FINAL)
                .build();
        ExamenRequest request = new ExamenRequest(
                "Architecture", date, LocalTime.of(10, 0), 60, "Amphi A", "GL3-A", TypeExamen.PARTIEL);

        when(examenRepository.findBySalleIgnoreCaseAndDateExamen("Amphi A", date))
                .thenReturn(List.of(existant));

        assertThatThrownBy(() -> examenService.creer(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("déjà réservée");

        verify(examenRepository, never()).save(any(Examen.class));
    }

    @Test
    void creerExamen_horairesNonChevauchants_pasDeConflit() {
        Examen existant = Examen.builder()
                .idExamen(7L).matiere("BDD").dateExamen(date).heureDebut(LocalTime.of(9, 0))
                .dureeMinutes(60).salle("Amphi A").classe("GL3-B").typeExamen(TypeExamen.FINAL)
                .build();
        ExamenRequest request = new ExamenRequest(
                "Architecture", date, LocalTime.of(10, 0), 60, "Amphi A", "GL3-A", TypeExamen.PARTIEL);
        Examen entite = Examen.builder().build();
        ExamenResponse response = new ExamenResponse(
                2L, "Architecture", date, LocalTime.of(10, 0), 60, LocalTime.of(11, 0),
                "Amphi A", "GL3-A", TypeExamen.PARTIEL);

        when(examenRepository.findBySalleIgnoreCaseAndDateExamen("Amphi A", date))
                .thenReturn(List.of(existant));
        when(examenMapper.toEntity(request)).thenReturn(entite);
        when(examenRepository.save(entite)).thenReturn(entite);
        when(examenMapper.toResponse(entite)).thenReturn(response);

        ExamenResponse resultat = examenService.creer(request);

        assertThat(resultat.idExamen()).isEqualTo(2L);
        verify(examenRepository).save(entite);
    }

    @Test
    void creerExamen_horaireTraversantMinuit_retourne400() {
        ExamenRequest request = new ExamenRequest(
                "Architecture", date, LocalTime.of(23, 30), 60, "Amphi A", "GL3-A", TypeExamen.PARTIEL);

        assertThatThrownBy(() -> examenService.creer(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("minuit");

        verify(examenRepository, never()).findBySalleIgnoreCaseAndDateExamen(any(), any());
    }

    @Test
    void modifierExamen_metAJourLesDonnees() {
        Examen existant = Examen.builder()
                .idExamen(1L).matiere("Ancienne").dateExamen(date).heureDebut(LocalTime.of(9, 0))
                .dureeMinutes(60).salle("Amphi A").classe("GL3-A").typeExamen(TypeExamen.PARTIEL)
                .build();
        ExamenRequest request = new ExamenRequest(
                "Nouvelle matière", date, LocalTime.of(9, 0), 90, "Amphi A", "GL3-A", TypeExamen.PARTIEL);
        ExamenResponse response = new ExamenResponse(
                1L, "Nouvelle matière", date, LocalTime.of(9, 0), 90, LocalTime.of(10, 30),
                "Amphi A", "GL3-A", TypeExamen.PARTIEL);

        when(examenRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(examenRepository.findBySalleIgnoreCaseAndDateExamenAndIdExamenNot("Amphi A", date, 1L))
                .thenReturn(List.of());
        when(examenRepository.save(existant)).thenReturn(existant);
        when(examenMapper.toResponse(existant)).thenReturn(response);

        ExamenResponse resultat = examenService.modifier(1L, request);

        assertThat(resultat.matiere()).isEqualTo("Nouvelle matière");
        verify(examenMapper).updateEntity(existant, request);
        verify(examenRepository).save(existant);
    }

    @Test
    void supprimerExamen_supprimeAussiLesResultats() {
        Examen existant = Examen.builder().idExamen(3L).build();
        when(examenRepository.findById(3L)).thenReturn(Optional.of(existant));

        examenService.supprimer(3L);

        verify(resultatExamenRepository).deleteByExamen_IdExamen(3L);
        verify(examenRepository).delete(existant);
    }

    @Test
    void consulterExamenInexistant_retourne404() {
        when(examenRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> examenService.consulter(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void consulterExamen_etudiantAutreClasse_retourne403() {
        Examen existant = Examen.builder().idExamen(1L).classe("GL3-B").build();
        when(examenRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(currentUserService.isEtudiant()).thenReturn(true);
        when(currentUserService.isStaff()).thenReturn(false);
        when(studentIdentityService.getCurrentClasse()).thenReturn("GL3-A");

        assertThatThrownBy(() -> examenService.consulter(1L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listerExamens_etudiant_neVoitQueSaClasse() {
        Examen examen = Examen.builder().idExamen(1L).classe("GL3-A").build();
        ExamenResponse response = new ExamenResponse(
                1L, "Architecture", date, LocalTime.of(9, 0), 120, LocalTime.of(11, 0),
                "Amphi A", "GL3-A", TypeExamen.PARTIEL);

        when(currentUserService.isEtudiant()).thenReturn(true);
        when(currentUserService.isStaff()).thenReturn(false);
        when(studentIdentityService.getCurrentClasse()).thenReturn("GL3-A");
        when(examenRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(examen));
        when(examenMapper.toResponseList(List.of(examen))).thenReturn(List.of(response));

        List<ExamenResponse> resultats = examenService.lister(null, "GL3-B", null, null, null);

        assertThat(resultats).hasSize(1);
        ArgumentCaptor<Specification<Examen>> captor = ArgumentCaptor.forClass(Specification.class);
        verify(examenRepository).findAll(captor.capture(), any(Sort.class));
        assertThat(captor.getValue()).isNotNull();
    }

    @Test
    void obtenirExamen_utilisePourLesResultats() {
        Examen existant = Examen.builder().idExamen(5L).build();
        when(examenRepository.findById(5L)).thenReturn(Optional.of(existant));

        Examen resultat = examenService.obtenirExamen(5L);

        assertThat(resultat.getIdExamen()).isEqualTo(5L);
    }

    @Test
    void obtenirExamen_inexistant_leve404() {
        when(examenRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> examenService.obtenirExamen(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
