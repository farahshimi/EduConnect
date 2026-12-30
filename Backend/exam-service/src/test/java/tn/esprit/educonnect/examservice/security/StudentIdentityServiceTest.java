package tn.esprit.educonnect.examservice.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.esprit.educonnect.examservice.dto.DossierAcademiqueDto;
import tn.esprit.educonnect.examservice.dto.StudentInfo;
import tn.esprit.educonnect.examservice.exception.ForbiddenException;
import tn.esprit.educonnect.examservice.service.StudentDirectoryService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentIdentityServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private StudentDirectoryService studentDirectoryService;

    @InjectMocks
    private StudentIdentityService studentIdentityService;

    @Test
    void getCurrentStudent_utiliseLesClaimsSignesSansAppelReseau() {
        when(currentUserService.getJwt()).thenReturn(jwt("kc-10"));
        when(currentUserService.getClaimAsLong("etudiantId")).thenReturn(10L);
        when(currentUserService.getClaimAsString("classe")).thenReturn("GL3-A");

        StudentInfo info = studentIdentityService.getCurrentStudent();

        assertThat(info.idEtudiant()).isEqualTo(10L);
        assertThat(info.keycloakId()).isEqualTo("kc-10");
        assertThat(info.classe()).isEqualTo("GL3-A");
        verifyNoInteractions(studentDirectoryService);
    }

    @Test
    void getCurrentStudent_sansClaimEtudiant_retrouveLeProfilParKeycloakId() {
        StudentInfo attendu = new StudentInfo(20L, "kc-20", "GL3-B", "Ben Ali", "Sara");
        when(currentUserService.getJwt()).thenReturn(jwt("kc-20"));
        when(currentUserService.getClaimAsLong("etudiantId")).thenReturn(null);
        when(currentUserService.getClaimAsLong("studentId")).thenReturn(null);
        when(currentUserService.getClaimAsString("classe")).thenReturn(null);
        when(studentDirectoryService.trouverParKeycloakId("kc-20")).thenReturn(attendu);

        StudentInfo info = studentIdentityService.getCurrentStudent();

        assertThat(info).isEqualTo(attendu);
        verify(studentDirectoryService).trouverParKeycloakId("kc-20");
    }

    @Test
    void getCurrentClasse_sansClasseDisponible_retourne403() {
        when(currentUserService.getJwt()).thenReturn(jwt("kc-10"));
        when(currentUserService.getClaimAsLong("etudiantId")).thenReturn(10L);
        when(currentUserService.getClaimAsString("classe")).thenReturn(null);
        when(studentDirectoryService.getDossier(10L))
                .thenReturn(new DossierAcademiqueDto(null));

        assertThatThrownBy(() -> studentIdentityService.getCurrentClasse())
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("classe");
    }

    @Test
    void verifierAccesEtudiant_autoriseUnEtudiantASesPropresResultats() {
        when(currentUserService.isStaff()).thenReturn(false);
        when(currentUserService.isEtudiant()).thenReturn(true);
        when(currentUserService.getJwt()).thenReturn(jwt("kc-10"));
        when(currentUserService.getClaimAsLong("etudiantId")).thenReturn(10L);

        studentIdentityService.verifierAccesEtudiant(10L);

        verify(studentDirectoryService, never()).trouverParKeycloakId(any());
    }

    @Test
    void verifierAccesEtudiant_refuseLesResultatsDUnAutreEtudiant() {
        when(currentUserService.isStaff()).thenReturn(false);
        when(currentUserService.isEtudiant()).thenReturn(true);
        when(currentUserService.getJwt()).thenReturn(jwt("kc-10"));
        when(currentUserService.getClaimAsLong("etudiantId")).thenReturn(10L);

        assertThatThrownBy(() -> studentIdentityService.verifierAccesEtudiant(11L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("propres résultats");
    }

    @Test
    void verifierAccesEtudiant_autoriseLePersonnel() {
        when(currentUserService.isStaff()).thenReturn(true);

        studentIdentityService.verifierAccesEtudiant(99L);

        verify(currentUserService).isStaff();
        verify(currentUserService, never()).isEtudiant();
    }

    @Test
    void verifierAccesEtudiant_refuseUnUtilisateurSansRoleAutorise() {
        when(currentUserService.isStaff()).thenReturn(false);
        when(currentUserService.isEtudiant()).thenReturn(false);

        assertThatThrownBy(() -> studentIdentityService.verifierAccesEtudiant(10L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("autorisé");
    }

    @Test
    void getCurrentStudent_sansJeton_retourne403() {
        when(currentUserService.getJwt()).thenReturn(null);

        assertThatThrownBy(() -> studentIdentityService.getCurrentStudent())
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("jeton");
    }

    @Test
    void changementDeClassePrisEnCompteImmediatement() {
        when(currentUserService.getJwt()).thenReturn(jwt("kc-10"));
        when(currentUserService.getClaimAsLong("etudiantId")).thenReturn(10L);
        when(studentDirectoryService.getDossier(10L)).thenReturn(
                new DossierAcademiqueDto("A"),
                new DossierAcademiqueDto("B"));
        assertThat(studentIdentityService.getCurrentClasse()).isEqualTo("A");
        assertThat(studentIdentityService.getCurrentClasse()).isEqualTo("B");
    }

    private Jwt jwt(String subject) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(subject)
                .claim("preferred_username", subject)
                .build();
    }
}
