package tn.esprit.educonnect.examservice.service;

import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tn.esprit.educonnect.examservice.exception.BusinessException;
import tn.esprit.educonnect.examservice.exception.StudentServiceUnavailableException;
import tn.esprit.educonnect.examservice.feign.StudentClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentDirectoryServiceTest {
    private final StudentClient client = mock(StudentClient.class);
    private final StudentDirectoryService service = new StudentDirectoryService(client);

    @ParameterizedTest
    @CsvSource({"401,401", "403,403", "404,404", "500,503", "-1,503"})
    void statutDistant(int distant, int attendu) {
        var erreur = mock(FeignException.class);
        when(erreur.status()).thenReturn(distant);
        when(client.getDossier(1L)).thenThrow(erreur);
        when(client.getEtudiant(1L)).thenThrow(erreur);
        assertEquals(attendu, assertThrows(BusinessException.class, () -> service.getDossier(1L)).getStatus().value());
        assertEquals(attendu, assertThrows(BusinessException.class, () -> service.getEtudiant(1L)).getStatus().value());
    }

    @Test
    void reponseVide() {
        when(client.getAllEtudiants()).thenReturn(null);
        assertThrows(StudentServiceUnavailableException.class, service::getAll);
    }
}
