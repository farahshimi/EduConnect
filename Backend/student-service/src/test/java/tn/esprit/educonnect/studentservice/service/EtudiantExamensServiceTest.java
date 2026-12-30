package tn.esprit.educonnect.studentservice.service;

import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.educonnect.studentservice.client.ExamClient;
import tn.esprit.educonnect.studentservice.dto.ExamenSummary;
import tn.esprit.educonnect.studentservice.entity.DossierAcademique;
import tn.esprit.educonnect.studentservice.entity.Etudiant;
import tn.esprit.educonnect.studentservice.exception.DossierAcademiqueNotFoundException;
import tn.esprit.educonnect.studentservice.exception.ExamServiceUnavailableException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantExamensServiceTest {

    @Mock
    private EtudiantService etudiantService;

    @Mock
    private DossierAcademiqueService dossierService;

    @Mock
    private ExamClient examClient;

    @InjectMocks
    private EtudiantExamensService service;

    @Test
    void getExamensCallsExamWithDossierClassAndCallerToken() {
        long studentId = 7L;
        String authorization = "Bearer signed-token";
        DossierAcademique dossier = new DossierAcademique();
        dossier.setClasse("GL3-A");
        ExamenSummary exam = new ExamenSummary(
                3L, "Microservices", LocalDate.of(2026, 12, 30),
                LocalTime.of(9, 0), 120, LocalTime.of(11, 0),
                "A1", "GL3-A", "FINAL"
        );
        when(etudiantService.getById(studentId)).thenReturn(new Etudiant());
        when(dossierService.getByEtudiant(studentId)).thenReturn(dossier);
        when(examClient.getByClass("GL3-A", authorization)).thenReturn(List.of(exam));

        var response = service.getExamens(studentId, authorization);

        assertEquals(studentId, response.etudiantId());
        assertEquals("GL3-A", response.classe());
        assertEquals(List.of(exam), response.examens());
        verify(examClient).getByClass("GL3-A", authorization);
    }

    @Test
    void getExamensDoesNotCallExamWhenStudentHasNoDossier() {
        long studentId = 7L;
        when(etudiantService.getById(studentId)).thenReturn(new Etudiant());
        when(dossierService.getByEtudiant(studentId))
                .thenThrow(new DossierAcademiqueNotFoundException(studentId));

        assertThrows(
                DossierAcademiqueNotFoundException.class,
                () -> service.getExamens(studentId, "Bearer signed-token")
        );

        verify(examClient, never()).getByClass(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void getExamensReportsExamAvailabilityErrors() {
        long studentId = 7L;
        DossierAcademique dossier = new DossierAcademique();
        dossier.setClasse("GL3-A");
        FeignException feignException = mock(FeignException.class);
        when(feignException.status()).thenReturn(503);
        when(etudiantService.getById(studentId)).thenReturn(new Etudiant());
        when(dossierService.getByEtudiant(studentId)).thenReturn(dossier);
        when(examClient.getByClass("GL3-A", "Bearer signed-token"))
                .thenThrow(feignException);

        assertThrows(
                ExamServiceUnavailableException.class,
                () -> service.getExamens(studentId, "Bearer signed-token")
        );
    }
}
