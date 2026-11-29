package tn.esprit.educonnect.examservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.educonnect.examservice.client.StudentDirectoryService;
import tn.esprit.educonnect.examservice.dto.ResultatRequest;
import tn.esprit.educonnect.examservice.dto.ResultatResponse;
import tn.esprit.educonnect.examservice.dto.ResultatUpdateRequest;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.entity.ResultatExamen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.event.ResultatEventPublisher;
import tn.esprit.educonnect.examservice.event.ResultatPublieEvent;
import tn.esprit.educonnect.examservice.exception.BadRequestException;
import tn.esprit.educonnect.examservice.exception.ConflictException;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.examservice.mapper.ResultatMapper;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResultatServiceTest {

    @Mock
    private ResultatExamenRepository resultatRepository;

    @Mock
    private ExamenRepository examenRepository;

    @Mock
    private StudentDirectoryService studentDirectoryService;

    @Mock
    private StudentIdentityService studentIdentityService;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private ResultatEventPublisher resultatEventPublisher;

    private ResultatService resultatService;

    private final LocalDate dateExamen = LocalDate.of(2026, 12, 15);

    @BeforeEach
    void setUp() {
        resultatService = new ResultatService(
                resultatRepository,
                examenRepository,
                new ResultatMapper(),
                studentDirectoryService,
                studentIdentityService,
                currentUserService,
                resultatEventPublisher
        );
    }

    @Test
    void saisirNoteValide_enregistreUnResultatNonPublie() {
        Examen examen = examen(1L, "GL3-A");
        when(examenRepository.findById(1L)).thenReturn(Optional.of(examen));
        when(resultatRepository.existsByExamen_IdExamenAndEtudiantId(1L, 10L)).thenReturn(false);
        when(resultatRepository.save(any(ResultatExamen.class))).thenAnswer(invocation -> {
            ResultatExamen resultat = invocation.getArgument(0);
            resultat.setIdResultat(5L);
            return resultat;
        });

        ResultatResponse response = resultatService.saisir(new ResultatRequest(1L, 10L, 14.5));

        assertThat(response.idResultat()).isEqualTo(5L);
        assertThat(response.note()).isEqualTo(14.5);
        assertThat(response.statutPublication()).isEqualTo(StatutPublication.NON_PUBLIE);
        assertThat(response.datePublication()).isNull();
        assertThat(response.matiere()).isEqualTo("Architecture");
        assertThat(response.classe()).isEqualTo("GL3-A");

        ArgumentCaptor<ResultatExamen> captor = ArgumentCaptor.forClass(ResultatExamen.class);
        verify(resultatRepository).save(captor.capture());
        assertThat(captor.getValue().getEtudiantId()).isEqualTo(10L);
        assertThat(captor.getValue().getNote()).isEqualTo(14.5);
        assertThat(captor.getValue().getStatutPublication()).isEqualTo(StatutPublication.NON_PUBLIE);
        verify(studentDirectoryService).verifierEtudiant(10L, "GL3-A");
    }

    @Test
    void saisirNoteSuperieureA20_retourne400() {
        assertThatThrownBy(() -> resultatService.saisir(new ResultatRequest(1L, 10L, 20.5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("entre 0 et 20");

        verifyNoInteractions(examenRepository, resultatRepository, studentDirectoryService);
    }

    @Test
    void saisirNoteNegative_retourne400() {
        assertThatThrownBy(() -> resultatService.saisir(new ResultatRequest(1L, 10L, -0.5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("entre 0 et 20");

        verifyNoInteractions(examenRepository, resultatRepository, studentDirectoryService);
    }

    @Test
    void saisirNoteAuxBornes_estAcceptee() {
        Examen examen = examen(1L, "GL3-A");
        when(examenRepository.findById(1L)).thenReturn(Optional.of(examen));
        when(resultatRepository.existsByExamen_IdExamenAndEtudiantId(1L, 10L)).thenReturn(false);
        when(resultatRepository.save(any(ResultatExamen.class))).thenAnswer(invocation -> {
            ResultatExamen resultat = invocation.getArgument(0);
            resultat.setIdResultat(6L);
            return resultat;
        });

        ResultatResponse zero = resultatService.saisir(new ResultatRequest(1L, 10L, 0.0));
        ResultatResponse vingt = resultatService.saisir(new ResultatRequest(1L, 11L, 20.0));

        assertThat(zero.note()).isZero();
        assertThat(vingt.note()).isEqualTo(20.0);
    }

    @Test
    void saisirResultatDuplique_retourne409() {
        Examen examen = examen(1L, "GL3-A");
        when(examenRepository.findById(1L)).thenReturn(Optional.of(examen));
        when(resultatRepository.existsByExamen_IdExamenAndEtudiantId(1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> resultatService.saisir(new ResultatRequest(1L, 10L, 12.0)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("déjà");

        verify(resultatRepository, never()).save(any(ResultatExamen.class));
        verifyNoInteractions(studentDirectoryService);
    }

    @Test
    void saisirPourExamenInexistant_retourne404() {
        when(examenRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resultatService.saisir(new ResultatRequest(99L, 10L, 12.0)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(resultatRepository, never()).save(any(ResultatExamen.class));
    }

    @Test
    void modifierNoteNonPubliee_metAJourLaNote() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 8.0, StatutPublication.NON_PUBLIE);
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));
        when(resultatRepository.save(resultat)).thenReturn(resultat);

        ResultatResponse response = resultatService.modifier(5L, new ResultatUpdateRequest(16.0));

        assertThat(response.note()).isEqualTo(16.0);
        assertThat(resultat.getNote()).isEqualTo(16.0);
        verify(resultatRepository).save(resultat);
    }

    @Test
    void modifierNotePubliee_retourne409() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 12.0, StatutPublication.PUBLIE);
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));

        assertThatThrownBy(() -> resultatService.modifier(5L, new ResultatUpdateRequest(16.0)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("publiée");

        verify(resultatRepository, never()).save(any(ResultatExamen.class));
    }

    @Test
    void publierResultat_marquePublieEtEmetEvenement() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 14.5, StatutPublication.NON_PUBLIE);
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));
        when(resultatRepository.save(resultat)).thenReturn(resultat);

        ResultatResponse response = resultatService.publier(5L);

        assertThat(response.statutPublication()).isEqualTo(StatutPublication.PUBLIE);
        assertThat(response.datePublication()).isEqualTo(LocalDate.now());

        ArgumentCaptor<ResultatPublieEvent> captor = ArgumentCaptor.forClass(ResultatPublieEvent.class);
        verify(resultatEventPublisher).publier(captor.capture());
        ResultatPublieEvent evenement = captor.getValue();

        assertThat(evenement.eventId()).isNotBlank();
        assertThat(evenement.idResultat()).isEqualTo(5L);
        assertThat(evenement.idExamen()).isEqualTo(1L);
        assertThat(evenement.etudiantId()).isEqualTo(10L);
        assertThat(evenement.matiere()).isEqualTo("Architecture");
        assertThat(evenement.classe()).isEqualTo("GL3-A");
        assertThat(evenement.note()).isEqualTo(14.5);
        assertThat(evenement.datePublication()).isEqualTo(LocalDate.now());
    }

    @Test
    void publierResultatDejaPublie_nEmetPasDeSecondEvenement() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 14.5, StatutPublication.PUBLIE);
        resultat.setDatePublication(LocalDate.of(2026, 12, 20));
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));

        ResultatResponse response = resultatService.publier(5L);

        assertThat(response.statutPublication()).isEqualTo(StatutPublication.PUBLIE);
        verify(resultatRepository, never()).save(any(ResultatExamen.class));
        verify(resultatEventPublisher, never()).publier(any(ResultatPublieEvent.class));
    }

    @Test
    void publication_resteOperationnelleSiAnalyticsEstIndisponible() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 14.5, StatutPublication.NON_PUBLIE);
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));
        when(resultatRepository.save(resultat)).thenReturn(resultat);
        doThrow(new RuntimeException("Analytics indisponible"))
                .when(resultatEventPublisher).publier(any(ResultatPublieEvent.class));

        ResultatResponse response = resultatService.publier(5L);

        assertThat(response.statutPublication()).isEqualTo(StatutPublication.PUBLIE);
        assertThat(resultat.getDatePublication()).isEqualTo(LocalDate.now());
    }

    @Test
    void listerParEtudiant_etudiant_neRecoitQueSesResultatsPublies() {
        ResultatExamen publie = resultat(5L, examen(1L, "GL3-A"), 10L, 12.0, StatutPublication.PUBLIE);
        publie.setDatePublication(LocalDate.of(2026, 12, 20));
        when(currentUserService.isStaff()).thenReturn(false);
        when(currentUserService.isEtudiant()).thenReturn(true);
        when(resultatRepository
                .findByEtudiantIdAndStatutPublicationOrderByExamen_DateExamenDescExamen_HeureDebutDesc(
                        10L, StatutPublication.PUBLIE))
                .thenReturn(List.of(publie));

        List<ResultatResponse> resultats = resultatService.listerParEtudiant(10L);

        assertThat(resultats).hasSize(1);
        assertThat(resultats.getFirst().statutPublication()).isEqualTo(StatutPublication.PUBLIE);
        verify(studentIdentityService).verifierAccesEtudiant(10L);
        verify(resultatRepository, never())
                .findByEtudiantIdOrderByExamen_DateExamenDescExamen_HeureDebutDesc(10L);
    }

    @Test
    void listerParEtudiant_etudiantEtranger_estRefuse() {
        doThrow(new ForbiddenException("ACCES_RESULTATS_ETRANGER",
                "Un étudiant ne peut consulter que ses propres résultats."))
                .when(studentIdentityService).verifierAccesEtudiant(11L);

        assertThatThrownBy(() -> resultatService.listerParEtudiant(11L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("propres résultats");

        verifyNoInteractions(resultatRepository);
    }

    @Test
    void consulterResultatNonPublie_enTantQuEtudiant_retourne403() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 12.0, StatutPublication.NON_PUBLIE);
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));
        when(currentUserService.isStaff()).thenReturn(false);
        when(currentUserService.isEtudiant()).thenReturn(true);

        assertThatThrownBy(() -> resultatService.consulter(5L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("pas encore publié");

        verify(studentIdentityService).verifierAccesEtudiant(10L);
    }

    @Test
    void consulterResultatPublie_enTantQuEtudiant_estAutorise() {
        ResultatExamen resultat = resultat(5L, examen(1L, "GL3-A"), 10L, 12.0, StatutPublication.PUBLIE);
        resultat.setDatePublication(LocalDate.of(2026, 12, 20));
        when(resultatRepository.findById(5L)).thenReturn(Optional.of(resultat));
        when(currentUserService.isStaff()).thenReturn(false);
        when(currentUserService.isEtudiant()).thenReturn(true);

        ResultatResponse response = resultatService.consulter(5L);

        assertThat(response.statutPublication()).isEqualTo(StatutPublication.PUBLIE);
        verify(studentIdentityService).verifierAccesEtudiant(10L);
    }

    @Test
    void consulterResultatInexistant_retourne404() {
        when(resultatRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resultatService.consulter(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    private Examen examen(Long id, String classe) {
        return Examen.builder()
                .idExamen(id)
                .matiere("Architecture")
                .dateExamen(dateExamen)
                .heureDebut(LocalTime.of(9, 0))
                .dureeMinutes(120)
                .salle("Amphi A")
                .classe(classe)
                .typeExamen(TypeExamen.PARTIEL)
                .build();
    }

    private ResultatExamen resultat(
            Long id,
            Examen examen,
            Long etudiantId,
            Double note,
            StatutPublication statut
    ) {
        return ResultatExamen.builder()
                .idResultat(id)
                .examen(examen)
                .etudiantId(etudiantId)
                .note(note)
                .statutPublication(statut)
                .build();
    }
}
