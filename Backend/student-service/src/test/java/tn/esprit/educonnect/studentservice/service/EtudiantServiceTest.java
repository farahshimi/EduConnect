package tn.esprit.educonnect.studentservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.educonnect.studentservice.entity.Etudiant;
import tn.esprit.educonnect.studentservice.exception.EtudiantConflictException;
import tn.esprit.educonnect.studentservice.repository.EtudiantRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantServiceTest {

    @Mock
    private EtudiantRepository repository;

    @InjectMocks
    private EtudiantService service;

    @Test
    void createRejectsDuplicateMatriculeWithConflictCode() {
        Etudiant etudiant = new Etudiant();
        etudiant.setMatricule("ETU-001");
        when(repository.existsByMatricule("ETU-001")).thenReturn(true);

        EtudiantConflictException exception = assertThrows(
                EtudiantConflictException.class,
                () -> service.create(etudiant)
        );

        assertEquals("MATRICULE_DUPLIQUE", exception.getCode());
        verify(repository, never()).save(etudiant);
    }

    @Test
    void createRejectsDuplicateEmailWithConflictCode() {
        Etudiant etudiant = new Etudiant();
        etudiant.setMatricule("ETU-002");
        etudiant.setEmail("existing@example.test");
        when(repository.existsByMatricule("ETU-002")).thenReturn(false);
        when(repository.existsByEmail("existing@example.test")).thenReturn(true);

        EtudiantConflictException exception = assertThrows(
                EtudiantConflictException.class,
                () -> service.create(etudiant)
        );

        assertEquals("EMAIL_DUPLIQUE", exception.getCode());
        verify(repository, never()).save(etudiant);
    }
}
